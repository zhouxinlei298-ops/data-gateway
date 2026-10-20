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

    private final TenantSmsConfigRepository tenantSmsConfigRepository;

    private final SmsConfigRepository smsConfigRepository;

    private final SmsTemplateRepository smsTemplateRepository;

    private final ObjectProvider<ApplicationEventPublisher> eventPublisherProvider;

    private final ConcurrentMap<String, TenantSmsService> smsServices = new ConcurrentHashMap<>();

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
                SmsConfig smsConfig = resolveSmsConfig(tenantId);
                if (existing != null && existing.getConfigId().equals(smsConfig.getId())
                        && existing.getConfigVersion().equals(smsConfig.getConfigVersion())) {
                    return existing;
                }
                return createSmsService(tenantId, smsConfig);
            });
        }
        catch (RuntimeException e) {
            // 挂载禁用/删除后 compute 会保留旧值；失败时必须清除，避免旧租户客户端继续发送。
            smsServices.remove(tenantId);
            throw e;
        }
    }

    private SmsConfig resolveSmsConfig(String tenantId) {
        List<TenantSmsConfig> mounts = tenantSmsConfigRepository.listEnabledByTenantId(tenantId);
        ArgumentAssert.notEmpty(mounts, "未找到租户[{}]的短信配置", tenantId);
        List<TenantSmsConfig> defaults = mounts.stream()
                .filter(mount -> Boolean.TRUE.equals(mount.getIsDefault()))
                .toList();
        ArgumentAssert.isTrue(defaults.size() <= 1, "租户[{}]配置了多个默认短信配置", tenantId);
        TenantSmsConfig mount = defaults.isEmpty() ? mounts.get(0) : defaults.get(0);
        SmsConfig smsConfig = smsConfigRepository.getEnabledById(mount.getSmsConfigId());
        ArgumentAssert.notNull(smsConfig, "租户[{}]短信配置不可用", tenantId);
        return smsConfig;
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
