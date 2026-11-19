package org.apollo.data.gateway.infrastructure.framework.sms;

import java.util.List;

import org.apollo.data.gateway.domain.repository.system.SmsConfigRepository;
import org.apollo.data.gateway.domain.repository.system.SmsTemplateRepository;
import org.apollo.data.gateway.domain.repository.system.TenantSmsConfigRepository;
import org.apollo.data.gateway.infrastructure.entity.system.SmsConfig;
import org.apollo.data.gateway.infrastructure.entity.system.SmsTemplate;
import org.apollo.data.gateway.infrastructure.entity.system.TenantSmsConfig;
import org.apollo.gateway.common.enums.SmsTemplateEnum;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * {@link TenantSmsClientProvider} 单元测试。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
class TenantSmsClientProviderTest {

    /**
     * 验证租户优先使用默认挂载，并解析配置表中的短信客户端。
     */
    @Test
    void resolvesDefaultMountedSmsConfigByTenantId() {
        TenantSmsConfigRepository tenantRepository = mock(TenantSmsConfigRepository.class);
        SmsConfigRepository configRepository = mock(SmsConfigRepository.class);
        SmsTemplateRepository templateRepository = mock(SmsTemplateRepository.class);
        when(tenantRepository.listEnabledByTenantId("tenant-a"))
            .thenReturn(List.of(mountedConfig("tenant-a", 1L, false), mountedConfig("tenant-a", 2L, true)));
        when(configRepository.getEnabledById(2L)).thenReturn(smsConfig(2L, "TENCENT"));

        TenantSmsService service = provider(tenantRepository, configRepository, templateRepository).get("tenant-a");

        assertThat(service.getTenantId()).isEqualTo("tenant-a");
        assertThat(service.getConfigVersion()).isEqualTo(3L);
        assertThat(service.getProperties().getRegister().name()).isEqualTo("TENCENT");
        assertThat(service.getProperties().getSign()).isEqualTo("签名B");
        assertThat(service.getProperties().getSdkAppId()).isEqualTo("sdk-b");
        assertThat(service.getProperties().getRegion()).isEqualTo("ap-guangzhou");
    }

    /**
     * 验证模板按短信配置和业务编码从模板表解析。
     */
    @Test
    void resolvesMountedSmsTemplate() {
        TenantSmsConfigRepository tenantRepository = mock(TenantSmsConfigRepository.class);
        SmsConfigRepository configRepository = mock(SmsConfigRepository.class);
        SmsTemplateRepository templateRepository = mock(SmsTemplateRepository.class);
        when(tenantRepository.listEnabledByTenantId("tenant-a")).thenReturn(List.of(mountedConfig("tenant-a", 1L, true)));
        when(configRepository.getEnabledById(1L)).thenReturn(smsConfig(1L, "ALIYUN"));
        SmsTemplate template = new SmsTemplate().setSmsConfigId(1L)
            .setTemplateCode(SmsTemplateEnum.MFA_SMS.name())
            .setTemplateName("双因子验证码")
            .setProviderTemplateId("SMS-001")
            .setContentTemplate("您的验证码是{}")
            .setStatus(true);
        when(templateRepository.getEnabledByConfigIdAndTemplateCode(1L, SmsTemplateEnum.MFA_SMS.name()))
            .thenReturn(template);

        TenantSmsClientProvider provider = provider(tenantRepository, configRepository, templateRepository);
        SmsTemplate resolved = provider.get("tenant-a").getTemplate(SmsTemplateEnum.MFA_SMS);

        assertThat(resolved.getProviderTemplateId()).isEqualTo("SMS-001");
        assertThat(resolved.getContentTemplate()).isEqualTo("您的验证码是{}");
    }

    /**
     * 验证挂载切换到相同版本的另一份配置时会重建客户端。
     */
    @Test
    void rebuildsClientWhenMountedConfigIdChangesAtSameVersion() {
        TenantSmsConfigRepository tenantRepository = mock(TenantSmsConfigRepository.class);
        SmsConfigRepository configRepository = mock(SmsConfigRepository.class);
        SmsTemplateRepository templateRepository = mock(SmsTemplateRepository.class);
        when(tenantRepository.listEnabledByTenantId("tenant-a")).thenReturn(List.of(mountedConfig("tenant-a", 1L, true)));
        when(configRepository.getEnabledById(1L)).thenReturn(smsConfig(1L, "ALIYUN"), smsConfig(2L, "TENCENT"));

        TenantSmsClientProvider provider = provider(tenantRepository, configRepository, templateRepository);
        TenantSmsService first = provider.get("tenant-a");
        TenantSmsService second = provider.get("tenant-a");

        assertThat(first.getConfigId()).isEqualTo(1L);
        assertThat(second.getConfigId()).isEqualTo(2L);
        assertThat(second.getProperties().getSign()).isEqualTo("签名B");
    }

    /**
     * 验证唯一挂载被禁用或删除后缓存会失效，后续恢复挂载时重建客户端。
     */
    @Test
    void evictsClientWhenMountedConfigDisappearsAndRebuildsAfterRestore() {
        TenantSmsConfigRepository tenantRepository = mock(TenantSmsConfigRepository.class);
        SmsConfigRepository configRepository = mock(SmsConfigRepository.class);
        SmsTemplateRepository templateRepository = mock(SmsTemplateRepository.class);
        when(tenantRepository.listEnabledByTenantId("tenant-a")).thenReturn(List.of(mountedConfig("tenant-a", 1L, true)),
                List.of(), List.of(mountedConfig("tenant-a", 1L, true)));
        SmsConfig rotated = smsConfig(1L, "ALIYUN").setAccessKeySecret("rotated-secret");
        when(configRepository.getEnabledById(1L)).thenReturn(smsConfig(1L, "ALIYUN"), rotated);

        TenantSmsClientProvider provider = provider(tenantRepository, configRepository, templateRepository);
        TenantSmsService first = provider.get("tenant-a");
        assertThat(first.getProperties().getAccessKeySecret()).isEqualTo("sk-1");

        assertThatThrownBy(() -> provider.get("tenant-a")).isInstanceOf(RuntimeException.class)
            .hasMessageContaining("master");

        TenantSmsService restored = provider.get("tenant-a");
        assertThat(restored.getConfigId()).isEqualTo(first.getConfigId());
        assertThat(restored.getConfigVersion()).isEqualTo(first.getConfigVersion());
        assertThat(restored.getProperties().getAccessKeySecret()).isEqualTo("rotated-secret");
    }

    /**
     * 验证未挂载配置的租户回退 master 默认短信配置，运行时归属 master 通道。
     */
    @Test
    void fallsBackToMasterMountedConfigWhenTenantMissing() {
        TenantSmsConfigRepository tenantRepository = mock(TenantSmsConfigRepository.class);
        SmsConfigRepository configRepository = mock(SmsConfigRepository.class);
        SmsTemplateRepository templateRepository = mock(SmsTemplateRepository.class);
        when(tenantRepository.listEnabledByTenantId("tenant-a")).thenReturn(List.of());
        when(tenantRepository.listEnabledByTenantId("master")).thenReturn(List.of(mountedConfig("master", 9L, true)));
        when(configRepository.getEnabledById(9L)).thenReturn(smsConfig(9L, "ALIYUN"));

        TenantSmsService service = provider(tenantRepository, configRepository, templateRepository).get("tenant-a");

        assertThat(service.getTenantId()).isEqualTo("master");
        assertThat(service.getConfigId()).isEqualTo(9L);
        assertThat(service.getProperties().getRegister().name()).isEqualTo("ALIYUN");
    }

    /**
     * 验证租户与 master 均未挂载配置时快速失败。
     */
    @Test
    void failsFastWhenTenantConfigurationIsMissing() {
        TenantSmsConfigRepository tenantRepository = mock(TenantSmsConfigRepository.class);
        SmsConfigRepository configRepository = mock(SmsConfigRepository.class);
        SmsTemplateRepository templateRepository = mock(SmsTemplateRepository.class);
        when(tenantRepository.listEnabledByTenantId("missing-tenant")).thenReturn(List.of());
        when(tenantRepository.listEnabledByTenantId("master")).thenReturn(List.of());

        TenantSmsClientProvider provider = provider(tenantRepository, configRepository, templateRepository);

        assertThatThrownBy(() -> provider.get("missing-tenant")).isInstanceOf(RuntimeException.class)
            .hasMessageContaining("master");
    }

    private TenantSmsClientProvider provider(TenantSmsConfigRepository tenantRepository,
            SmsConfigRepository configRepository, SmsTemplateRepository templateRepository) {
        @SuppressWarnings("unchecked")
        ObjectProvider<ApplicationEventPublisher> publisherProvider = mock(ObjectProvider.class);
        when(publisherProvider.getIfAvailable()).thenReturn(mock(ApplicationEventPublisher.class));
        return new TenantSmsClientProvider(tenantRepository, configRepository, templateRepository, publisherProvider);
    }

    private TenantSmsConfig mountedConfig(String tenantId, Long configId, boolean isDefault) {
        return new TenantSmsConfig().setTenantId(tenantId)
            .setSmsConfigId(configId)
            .setIsDefault(isDefault)
            .setStatus(true);
    }

    private SmsConfig smsConfig(Long id, String provider) {
        SmsConfig smsConfig = new SmsConfig().setId(id)
            .setConfigCode("config-" + id)
            .setConfigName("短信配置-" + id)
            .setProvider(provider)
            .setSignName("TENCENT".equals(provider) ? "签名B" : "签名A")
            .setAccessKeyId("ak-" + id)
            .setAccessKeySecret("sk-" + id)
            .setStatus(true)
            .setConfigVersion(3L);
        if ("TENCENT".equals(provider)) {
            smsConfig.setSdkAppId("sdk-b").setRegion("ap-guangzhou");
        }
        else {
            smsConfig.setEndpoint("https://sms-unit.test");
        }
        return smsConfig;
    }

}
