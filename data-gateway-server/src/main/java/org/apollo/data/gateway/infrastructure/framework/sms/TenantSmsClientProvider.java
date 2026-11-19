package org.apollo.data.gateway.infrastructure.framework.sms;

import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.sms.autoconfigure.SmsProperties;
import com.github.sparkzxl.sms.constant.enums.SmsRegister;
import com.github.sparkzxl.sms.executor.AbstractSmsExecutor;
import com.github.sparkzxl.sms.executor.AliYunSmsExecutor;
import com.github.sparkzxl.sms.executor.TencentSmsExecutor;
import com.github.sparkzxl.sms.factory.DefaultSmsFactory;
import com.github.sparkzxl.sms.service.ISmsService;
import com.github.sparkzxl.sms.service.SmsServiceImpl;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.domain.repository.system.SmsConfigRepository;
import org.apollo.data.gateway.domain.repository.system.SmsTemplateRepository;
import org.apollo.data.gateway.domain.repository.system.TenantSmsConfigRepository;
import org.apollo.data.gateway.infrastructure.entity.system.SmsConfig;
import org.apollo.data.gateway.infrastructure.entity.system.TenantSmsConfig;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 按租户解析并缓存短信客户端。
 *
 * <p>
 * 租户通过挂载表显式绑定短信配置；短信配置和模板本身不绑定应用。
 *
 * @author zhouxinlei
 * @see org.apollo.data.gateway.domain.repository.system.SmsConfigRepository
 * @since 2026-10-20
 */
@Component
public class TenantSmsClientProvider {

    /**
     * 默认租户ID：未指定租户或租户未挂载短信配置时，统一回退到 master 的默认短信配置。
     */
    public static final String DEFAULT_TENANT_ID = "master";

    private final TenantSmsConfigRepository tenantSmsConfigRepository;

    private final SmsConfigRepository smsConfigRepository;

    private final SmsTemplateRepository smsTemplateRepository;

    private final ObjectProvider<ApplicationEventPublisher> eventPublisherProvider;

    private final ConcurrentMap<String, TenantSmsService> smsServices = new ConcurrentHashMap<>();

    /**
     * 已解析归属租户的短信配置。
     *
     * @param tenantId  配置归属租户ID
     * @param smsConfig 短信配置
     */
    private record MountedSmsConfig(String tenantId, SmsConfig smsConfig) {
    }

    /**
     * 创建租户短信客户端提供器。
     *
     * @param tenantSmsConfigRepository 租户短信配置挂载仓储
     * @param smsConfigRepository       短信配置仓储
     * @param smsTemplateRepository     短信模板仓储
     * @param eventPublisherProvider    事件发布器提供器
     */
    public TenantSmsClientProvider(TenantSmsConfigRepository tenantSmsConfigRepository,
                                   SmsConfigRepository smsConfigRepository, SmsTemplateRepository smsTemplateRepository,
                                   ObjectProvider<ApplicationEventPublisher> eventPublisherProvider) {
        this.tenantSmsConfigRepository = tenantSmsConfigRepository;
        this.smsConfigRepository = smsConfigRepository;
        this.smsTemplateRepository = smsTemplateRepository;
        this.eventPublisherProvider = eventPublisherProvider;
    }

    /**
     * 获取租户专属短信运行时。
     *
     * @param tenantId 租户ID
     * @return 租户短信运行时
     */
    public TenantSmsService get(String tenantId) {
        ArgumentAssert.notEmpty(tenantId, "租户ID不能为空");
        try {
            return smsServices.compute(tenantId, (key, existing) -> {
                MountedSmsConfig mounted = resolveSmsConfig(tenantId);
                SmsConfig smsConfig = mounted.smsConfig();
                if (existing != null && existing.getConfigId().equals(smsConfig.getId())
                        && existing.getConfigVersion().equals(smsConfig.getConfigVersion())) {
                    return existing;
                }
                return createSmsService(mounted.tenantId(), smsConfig);
            });
        }
        catch (RuntimeException e) {
            // 挂载禁用/删除后 compute 会保留旧值；失败时必须清除，避免旧租户客户端继续发送。
            smsServices.remove(tenantId);
            throw e;
        }
    }

    /**
     * 解析租户实际生效的短信配置：优先租户自身挂载，未挂载时回退 master 默认短信配置。
     *
     * <p>
     * 与服务端发短信入口（允许租户ID为空）形成契约闭环：无论显式传入未挂载租户，
     * 还是调用方省略租户ID，最终都落到 master 默认配置，而不是直接失败。
     * </p>
     *
     * @param tenantId 请求租户ID
     * @return 归属租户与短信配置
     */
    private MountedSmsConfig resolveSmsConfig(String tenantId) {
        MountedSmsConfig mounted = resolveMountedSmsConfig(tenantId);
        if (mounted != null) {
            return mounted;
        }
        if (DEFAULT_TENANT_ID.equals(tenantId)) {
            ArgumentAssert.isTrue(false, "租户[{}]未挂载可用的短信配置", tenantId);
        }
        MountedSmsConfig fallback = resolveMountedSmsConfig(DEFAULT_TENANT_ID);
        ArgumentAssert.isTrue(fallback != null, "租户[{}]未挂载可用的短信配置", DEFAULT_TENANT_ID);
        return fallback;
    }

    private MountedSmsConfig resolveMountedSmsConfig(String tenantId) {
        List<TenantSmsConfig> mounts = tenantSmsConfigRepository.listEnabledByTenantId(tenantId);
        if (CollectionUtils.isEmpty(mounts)) {
            return null;
        }
        List<TenantSmsConfig> defaults = mounts.stream()
                .filter(mount -> Boolean.TRUE.equals(mount.getIsDefault()))
                .toList();
        ArgumentAssert.isTrue(defaults.size() <= 1, "租户[{}]配置了多个默认短信配置", tenantId);
        TenantSmsConfig mount = defaults.isEmpty() ? mounts.get(0) : defaults.get(0);
        SmsConfig smsConfig = smsConfigRepository.getEnabledById(mount.getSmsConfigId());
        if (smsConfig == null) {
            return null;
        }
        return new MountedSmsConfig(tenantId, smsConfig);
    }

    private TenantSmsService createSmsService(String tenantId, SmsConfig smsConfig) {
        SmsProperties smsProperties = buildSmsProperties(tenantId, smsConfig);
        AbstractSmsExecutor<?> executor = createExecutor(smsProperties);
        try {
            executor.afterPropertiesSet();
        } catch (Exception e) {
            throw new IllegalStateException("租户[" + tenantId + "]短信客户端初始化失败", e);
        }
        DefaultSmsFactory smsFactory = new DefaultSmsFactory();
        smsFactory.addExecutor(executor);
        ISmsService smsService = new SmsServiceImpl(smsFactory, smsProperties);
        return new TenantSmsService(smsService, smsProperties, tenantId, smsTemplateRepository, smsConfig.getId(),
                smsConfig.getConfigVersion());
    }

    private SmsProperties buildSmsProperties(String tenantId, SmsConfig smsConfig) {
        SmsProperties smsProperties = new SmsProperties();
        smsProperties.setEnabled(true);
        smsProperties.setRegister(parseProvider(tenantId, smsConfig.getProvider()));
        smsProperties.setSign(smsConfig.getSignName());
        smsProperties.setAccessKeyId(smsConfig.getAccessKeyId());
        smsProperties.setAccessKeySecret(smsConfig.getAccessKeySecret());
        smsProperties.setSdkAppId(smsConfig.getSdkAppId());
        smsProperties.setRegion(smsConfig.getRegion());
        smsProperties.setEndpoint(smsConfig.getEndpoint());
        validateSmsProperties(tenantId, smsProperties);
        return smsProperties;
    }

    private SmsRegister parseProvider(String tenantId, String provider) {
        ArgumentAssert.notEmpty(provider, "租户[{}]短信厂商不能为空", tenantId);
        try {
            return SmsRegister.valueOf(provider.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("租户[" + tenantId + "]短信厂商不支持: " + provider);
        }
    }

    private AbstractSmsExecutor<?> createExecutor(SmsProperties smsProperties) {
        ApplicationEventPublisher eventPublisher = eventPublisherProvider.getIfAvailable();
        if (smsProperties.getRegister() == SmsRegister.TENCENT) {
            return new TencentSmsExecutor(smsProperties, eventPublisher);
        }
        return new AliYunSmsExecutor(smsProperties, eventPublisher);
    }

    private void validateSmsProperties(String tenantId, SmsProperties smsProperties) {
        ArgumentAssert.notEmpty(smsProperties.getSign(), "租户[{}]短信签名不能为空", tenantId);
        ArgumentAssert.notEmpty(smsProperties.getAccessKeyId(), "租户[{}]短信AccessKey不能为空", tenantId);
        ArgumentAssert.notEmpty(smsProperties.getAccessKeySecret(), "租户[{}]短信SecretKey不能为空", tenantId);
        SmsRegister register = smsProperties.getRegister();
        if (register == SmsRegister.TENCENT) {
            ArgumentAssert.notEmpty(smsProperties.getSdkAppId(), "租户[{}]腾讯云短信应用ID不能为空", tenantId);
            ArgumentAssert.notEmpty(smsProperties.getRegion(), "租户[{}]腾讯云短信地域不能为空", tenantId);
        } else if (register == SmsRegister.ALIYUN) {
            ArgumentAssert.notEmpty(smsProperties.getEndpoint(), "租户[{}]短信Endpoint不能为空", tenantId);
        }
    }

}
