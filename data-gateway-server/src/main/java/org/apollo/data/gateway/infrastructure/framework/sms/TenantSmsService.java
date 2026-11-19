package org.apollo.data.gateway.infrastructure.framework.sms;

import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.sms.autoconfigure.SmsProperties;
import com.github.sparkzxl.sms.service.ISmsService;
import lombok.Getter;
import org.apollo.data.gateway.domain.repository.system.SmsTemplateRepository;
import org.apollo.data.gateway.infrastructure.entity.system.SmsTemplate;
import org.apollo.gateway.common.enums.SmsTemplateEnum;

/**
 * 按租户隔离的短信发送运行时。
 *
 * @author zhouxinlei
 * @see org.apollo.data.gateway.domain.repository.system.SmsTemplateRepository
 * @since 2026-10-20
 */
public final class TenantSmsService {

    /**
     * 获取租户专属短信服务。
     */
    @Getter
    private final ISmsService service;

    /**
     * 获取租户专属短信配置。
     */
    @Getter
    private final SmsProperties properties;

    /**
     * 获取租户ID。
     */
    @Getter
    private final String tenantId;

    private final SmsTemplateRepository templateRepository;

    private final Long configId;

    private final Long configVersion;

    /**
     * 创建租户短信运行时。
     *
     * @param service            短信服务
     * @param properties         短信配置
     * @param tenantId           租户ID
     * @param templateRepository 短信模板仓储
     * @param configId           短信配置ID
     * @param configVersion      短信配置版本
     */
    public TenantSmsService(ISmsService service, SmsProperties properties, String tenantId,
                            SmsTemplateRepository templateRepository, Long configId, Long configVersion) {
        this.service = service;
        this.properties = properties;
        this.tenantId = tenantId;
        this.templateRepository = templateRepository;
        this.configId = configId;
        this.configVersion = configVersion;
    }

    /**
     * 解析短信配置挂载的启用模板。
     *
     * @param smsTemplate 业务模板枚举
     * @return 数据库模板配置
     */
    public SmsTemplate getTemplate(SmsTemplateEnum smsTemplate) {
        if (smsTemplate == null) {
            throw new IllegalArgumentException("短信模板不能为空");
        }
        SmsTemplate template = templateRepository.getEnabledByConfigIdAndTemplateCode(configId, smsTemplate.name());
        ArgumentAssert.notNull(template, "未找到短信模板[{}]", smsTemplate.name());
        ArgumentAssert.notEmpty(template.getProviderTemplateId(), "短信模板[{}]厂商模板ID不能为空", smsTemplate.name());
        ArgumentAssert.notEmpty(template.getContentTemplate(), "短信模板[{}]内容模板不能为空", smsTemplate.name());
        return template;
    }

    Long getConfigVersion() {
        return configVersion;
    }

    Long getConfigId() {
        return configId;
    }

}
