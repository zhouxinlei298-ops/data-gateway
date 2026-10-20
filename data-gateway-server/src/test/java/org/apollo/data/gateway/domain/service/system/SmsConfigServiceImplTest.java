package org.apollo.data.gateway.domain.service.system;

import org.apollo.data.gateway.domain.model.dto.system.SmsConfigSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsConfigUpdateDTO;
import org.apollo.data.gateway.domain.repository.system.SmsConfigRepository;
import org.apollo.data.gateway.domain.repository.system.SmsTemplateRepository;
import org.apollo.data.gateway.domain.repository.system.TenantSmsConfigRepository;
import org.apollo.data.gateway.infrastructure.entity.system.SmsConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 短信配置管理安全契约测试。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
@ExtendWith(MockitoExtension.class)
class SmsConfigServiceImplTest {

    @org.junit.jupiter.api.BeforeEach
    void initializeMybatisMetadata() {
        com.baomidou.mybatisplus.core.metadata.TableInfoHelper
            .initTableInfo(
                    new org.apache.ibatis.builder.MapperBuilderAssistant(
                            new com.baomidou.mybatisplus.core.MybatisConfiguration(), "sms-config-test"),
                    SmsConfig.class);
    }

    @Mock
    private SmsConfigRepository smsConfigRepository;

    @Mock
    private SmsTemplateRepository smsTemplateRepository;

    @Mock
    private TenantSmsConfigRepository tenantSmsConfigRepository;

    /**
     * 腾讯云必须显式提供 SmsSdkAppId 和地域，避免把业务 appId 混入短信配置。
     */
    @Test
    void rejectsTencentConfigWithoutSdkAppId() {
        SmsConfigServiceImpl service = new SmsConfigServiceImpl(smsConfigRepository, smsTemplateRepository,
                tenantSmsConfigRepository);
        SmsConfigSaveDTO request = config("TENCENT");
        request.setSdkAppId(null);

        assertThatThrownBy(() -> service.save(request)).isInstanceOf(RuntimeException.class);
        verify(smsConfigRepository, org.mockito.Mockito.never()).save(any(SmsConfig.class));
    }

    /**
     * 配置编码在全局维度唯一。
     */
    @Test
    void rejectsDuplicateConfigCode() {
        SmsConfigServiceImpl service = new SmsConfigServiceImpl(smsConfigRepository, smsTemplateRepository,
                tenantSmsConfigRepository);
        when(smsConfigRepository.count(any())).thenReturn(1L);

        assertThatThrownBy(() -> service.save(config("ALIYUN"))).isInstanceOf(RuntimeException.class);
    }

    /**
     * 更新时 Secret 留空表示保留原值，响应层不能回传明文。
     */
    @Test
    void keepsExistingSecretWhenUpdateSecretIsBlank() {
        SmsConfigServiceImpl service = new SmsConfigServiceImpl(smsConfigRepository, smsTemplateRepository,
                tenantSmsConfigRepository);
        when(smsConfigRepository.getById(9L)).thenReturn(new SmsConfig());
        when(smsConfigRepository.count(any())).thenReturn(0L);
        when(smsConfigRepository.update(any(SmsConfig.class), any())).thenReturn(true);

        SmsConfigUpdateDTO request = updateConfig();
        request.setAccessKeySecret(" ");
        service.updateById(request);

        ArgumentCaptor<SmsConfig> captor = ArgumentCaptor.forClass(SmsConfig.class);
        verify(smsConfigRepository).update(captor.capture(), any());
        assertThat(captor.getValue().getAccessKeySecret()).isNull();
    }

    /**
     * 配置被模板或租户挂载引用时禁止删除。
     */
    @Test
    void rejectsDeleteWhenConfigIsReferenced() {
        SmsConfigServiceImpl service = new SmsConfigServiceImpl(smsConfigRepository, smsTemplateRepository,
                tenantSmsConfigRepository);
        when(smsConfigRepository.getOne(any())).thenReturn(new SmsConfig());
        when(smsTemplateRepository.count(any())).thenReturn(0L);
        when(tenantSmsConfigRepository.count(any())).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteById(1L)).isInstanceOf(RuntimeException.class);
        verify(smsConfigRepository, org.mockito.Mockito.never()).removeById(1L);
    }

    @Test
    void responseConversionCannotExposeSecret() throws Exception {
        SmsConfig entity = new SmsConfig().setId(1L).setAccessKeySecret("test-private-value");
        var vo = org.apollo.data.gateway.domain.convert.SmsConfigConvert.INSTANCE.convertSmsConfigVo(entity);
        String json = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(vo);
        assertThat(json).doesNotContain("test-private-value").doesNotContain("\"accessKeySecret\":");
        assertThat(vo.getAccessKeyConfigured()).isTrue();
        assertThat(vo.getAccessKeySecretMasked()).isEqualTo("******");
        assertThat(org.apollo.data.gateway.domain.convert.SmsConfigConvert.INSTANCE
            .convertSmsConfigVoList(java.util.List.of(entity))
            .getFirst()
            .getAccessKeySecretMasked()).isEqualTo("******");
    }

    /**
     * 新增配置同样拒绝管理端展示掩码，避免把占位符持久化为厂商凭据。
     */
    @ParameterizedTest
    @ValueSource(strings = { "******", " ****** " })
    void rejectsMaskedSecretOnCreate(String secret) {
        SmsConfigServiceImpl service = new SmsConfigServiceImpl(smsConfigRepository, smsTemplateRepository,
                tenantSmsConfigRepository);
        SmsConfigSaveDTO request = config("ALIYUN").setAccessKeySecret(secret);

        assertThatThrownBy(() -> service.save(request)).isInstanceOf(RuntimeException.class).hasMessageContaining("掩码");
        verify(smsConfigRepository, org.mockito.Mockito.never()).save(any(SmsConfig.class));
    }

    /**
     * 编辑配置时提交掩码必须报错，而不是覆盖已有真实密钥。
     */
    @ParameterizedTest
    @ValueSource(strings = { "******", " ****** " })
    void rejectsMaskedSecretOnUpdate(String secret) {
        SmsConfigServiceImpl service = new SmsConfigServiceImpl(smsConfigRepository, smsTemplateRepository,
                tenantSmsConfigRepository);
        when(smsConfigRepository.getById(9L)).thenReturn(new SmsConfig());
        when(smsConfigRepository.count(any())).thenReturn(0L);
        SmsConfigUpdateDTO request = updateConfig().setAccessKeySecret(secret);

        assertThatThrownBy(() -> service.updateById(request)).isInstanceOf(RuntimeException.class)
            .hasMessageContaining("掩码");
        verify(smsConfigRepository, org.mockito.Mockito.never()).update(any(SmsConfig.class), any());
    }

    private SmsConfigSaveDTO config(String provider) {
        SmsConfigSaveDTO request = new SmsConfigSaveDTO();
        request.setConfigCode("config-code");
        request.setConfigName("默认短信配置");
        request.setProvider(provider);
        request.setSignName("签名");
        request.setAccessKeyId("ak");
        request.setAccessKeySecret("sk");
        request.setStatus(true);
        if ("TENCENT".equals(provider)) {
            request.setSdkAppId("1400000000");
            request.setRegion("ap-guangzhou");
        }
        else {
            request.setEndpoint("https://sms.aliyuncs.com");
        }
        return request;
    }

    private SmsConfigUpdateDTO updateConfig() {
        SmsConfigUpdateDTO request = new SmsConfigUpdateDTO();
        request.setId(9L);
        request.setConfigCode("config-code");
        request.setConfigName("默认短信配置");
        request.setProvider("TENCENT");
        request.setSignName("签名");
        request.setAccessKeyId("ak");
        request.setSdkAppId("1400000000");
        request.setRegion("ap-guangzhou");
        request.setStatus(true);
        return request;
    }

}
