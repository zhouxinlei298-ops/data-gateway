package org.apollo.data.gateway.domain.service.system;

import org.apollo.data.gateway.domain.model.dto.system.SmsTemplateSaveDTO;
import org.apollo.data.gateway.domain.repository.system.SmsConfigRepository;
import org.apollo.data.gateway.domain.repository.system.SmsTemplateRepository;
import org.apollo.data.gateway.infrastructure.entity.system.SmsConfig;
import org.apollo.data.gateway.infrastructure.entity.system.SmsTemplate;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 模板配置以业务枚举名为编码，云厂商模板 ID 独立配置。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
class SmsTemplateServiceImplTest {

    private final SmsConfigRepository configs = mock(SmsConfigRepository.class);

    private final SmsTemplateRepository templates = mock(SmsTemplateRepository.class);

    private final SmsTemplateServiceImpl service = new SmsTemplateServiceImpl(templates, configs);

    @Test
    void rejectsProviderIdAsBusinessCode() {
        when(configs.getOne(any())).thenReturn(new SmsConfig());
        assertThatThrownBy(() -> service.save(request("SMS_217408224")))
                .isInstanceOf(RuntimeException.class).hasMessageContaining("SmsTemplateEnum");
    }

    @Test
    void rejectsDuplicateBusinessCodeWithinConfig() {
        when(configs.getOne(any())).thenReturn(new SmsConfig());
        when(templates.count(any())).thenReturn(1L);
        assertThatThrownBy(() -> service.save(request("REGISTER"))).isInstanceOf(RuntimeException.class);
    }

    @Test
    void acceptsEnumCodeWithIndependentProviderTemplate() {
        when(configs.getOne(any())).thenReturn(new SmsConfig());
        when(templates.count(any())).thenReturn(0L);
        when(templates.save(any(SmsTemplate.class))).thenReturn(true);
        assertThat(service.save(request("REGISTER"))).isTrue();
    }

    private SmsTemplateSaveDTO request(String businessCode) {
        return new SmsTemplateSaveDTO().setSmsConfigId(1L)
            .setTemplateCode(businessCode)
            .setTemplateName("注册验证")
            .setProviderTemplateId("vendor-template-id")
            .setContentTemplate("您的验证码为{code}")
            .setStatus(true);
    }

}
