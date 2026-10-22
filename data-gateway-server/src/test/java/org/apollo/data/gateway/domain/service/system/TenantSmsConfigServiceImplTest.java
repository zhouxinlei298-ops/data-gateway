package org.apollo.data.gateway.domain.service.system;

import java.util.List;

import org.apollo.data.gateway.domain.model.dto.system.TenantSmsConfigSaveDTO;
import org.apollo.data.gateway.domain.repository.system.SmsConfigRepository;
import org.apollo.data.gateway.domain.repository.system.TenantSmsConfigRepository;
import org.apollo.data.gateway.infrastructure.entity.system.SmsConfig;
import org.apollo.data.gateway.infrastructure.entity.system.TenantSmsConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 租户短信挂载事务契约测试。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
@ExtendWith(MockitoExtension.class)
class TenantSmsConfigServiceImplTest {

    @org.junit.jupiter.api.BeforeEach
    void initializeMybatisMetadata() {
        com.baomidou.mybatisplus.core.metadata.TableInfoHelper
            .initTableInfo(
                    new org.apache.ibatis.builder.MapperBuilderAssistant(
                            new com.baomidou.mybatisplus.core.MybatisConfiguration(), "sms-test"),
                    TenantSmsConfig.class);
    }

    @Mock
    private TenantSmsConfigRepository tenantSmsConfigRepository;

    @Mock
    private SmsConfigRepository smsConfigRepository;

    @Mock
    private org.apollo.data.gateway.domain.repository.system.TenantInfoRepository tenantInfoRepository;

    /**
     * 租户必须显式选择；设置默认挂载时，旧默认在同一事务中先被清空。
     */
    @Test
    void switchesDefaultMountWithExplicitTenant() {
        TenantSmsConfigServiceImpl service = new TenantSmsConfigServiceImpl(tenantSmsConfigRepository,
                smsConfigRepository, tenantInfoRepository);
        when(tenantInfoRepository.getOne(any()))
            .thenReturn(new org.apollo.data.gateway.infrastructure.entity.system.TenantInfo());
        when(smsConfigRepository.getOne(any())).thenReturn(new SmsConfig());
        when(tenantSmsConfigRepository.count(any())).thenReturn(0L);
        when(tenantSmsConfigRepository.update(any())).thenReturn(true);
        when(tenantSmsConfigRepository.save(any(TenantSmsConfig.class))).thenReturn(true);

        TenantSmsConfigSaveDTO request = new TenantSmsConfigSaveDTO();
        request.setTenantId("tenant-b");
        request.setSmsConfigId(2L);
        request.setIsDefault(true);
        request.setStatus(true);

        service.save(request);

        ArgumentCaptor<TenantSmsConfig> captor = ArgumentCaptor.forClass(TenantSmsConfig.class);
        verify(tenantSmsConfigRepository).save(captor.capture());
        verify(tenantSmsConfigRepository).update(any());
        assertThat(captor.getValue().getTenantId()).isEqualTo("tenant-b");
        assertThat(captor.getValue().getIsDefault()).isTrue();
    }

    /**
     * 不允许在同一租户下重复挂载同一个短信配置。
     */
    @Test
    void rejectsDuplicateMount() {
        TenantSmsConfigServiceImpl service = new TenantSmsConfigServiceImpl(tenantSmsConfigRepository,
                smsConfigRepository, tenantInfoRepository);
        when(tenantInfoRepository.getOne(any()))
            .thenReturn(new org.apollo.data.gateway.infrastructure.entity.system.TenantInfo());
        when(smsConfigRepository.getOne(any())).thenReturn(new SmsConfig());
        when(tenantSmsConfigRepository.count(any())).thenReturn(1L);

        TenantSmsConfigSaveDTO request = new TenantSmsConfigSaveDTO();
        request.setTenantId("tenant-b");
        request.setSmsConfigId(2L);
        request.setIsDefault(false);
        request.setStatus(true);

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.save(request))
            .isInstanceOf(RuntimeException.class);
    }

    /**
     * 列表展示补充租户和配置名称；编辑所需的主键字段仍保留在接口数据中。
     */
    @Test
    void fillsPageDisplayNames() {
        TenantSmsConfigServiceImpl service = new TenantSmsConfigServiceImpl(tenantSmsConfigRepository,
                smsConfigRepository, tenantInfoRepository);
        TenantSmsConfig mount = new TenantSmsConfig().setTenantId("tenant-b").setSmsConfigId(2L);
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<TenantSmsConfig> entityPage =
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(1, 10, 1);
        entityPage.setRecords(List.of(mount));
        when(tenantSmsConfigRepository.page(any(), any())).thenReturn(entityPage);
        org.apollo.data.gateway.infrastructure.entity.system.TenantInfo tenant =
                new org.apollo.data.gateway.infrastructure.entity.system.TenantInfo()
                        .setTenantId("tenant-b").setName("租户 B");
        when(tenantInfoRepository.list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class)))
                .thenReturn(List.of(tenant));
        SmsConfig config = new SmsConfig().setId(2L).setConfigName("短信配置 B");
        when(smsConfigRepository.listByIds(any())).thenReturn(List.of(config));

        var result = service.page(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(1, 10),
                new org.apollo.data.gateway.domain.model.dto.system.TenantSmsConfigDTO());

        assertThat(result.getRecords()).hasSize(1);
        assertThat(result.getRecords().getFirst().getTenantName()).isEqualTo("租户 B");
        assertThat(result.getRecords().getFirst().getSmsConfigName()).isEqualTo("短信配置 B");
        assertThat(result.getRecords().getFirst().getSmsConfigId()).isEqualTo(2L);
    }

}
