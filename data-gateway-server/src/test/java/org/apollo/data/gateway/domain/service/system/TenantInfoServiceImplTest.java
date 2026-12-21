package org.apollo.data.gateway.domain.service.system;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apollo.data.gateway.domain.model.dto.system.TenantInfoSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantInfoUpdateDTO;
import org.apollo.data.gateway.domain.repository.api.ApiHeaderRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRequestFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ApiResponseFieldRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationCryptoRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationSignatureRepository;
import org.apollo.data.gateway.domain.repository.application.EnvironmentVariableRepository;
import org.apollo.data.gateway.domain.repository.mapping.DataMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.system.IpAccessRuleRepository;
import org.apollo.data.gateway.domain.repository.system.PerformanceMetricRepository;
import org.apollo.data.gateway.domain.repository.system.TenantInfoRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.system.TenantInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 租户信息唯一性校验与删除兜底测试。
 *
 * <p>背景：历史上允许创建同名 tenant_id 的租户，删除租户按 tenant_id 级联删除
 * 业务数据，导致同名生产租户数据被误删。本测试守护四道防线：保存唯一性校验、
 * 更新唯一性校验、删除前 MASTER 租户拦截、删除前重复租户ID拦截。</p>
 *
 * @author zhouxinlei
 * @since 2026-11-19
 */
@ExtendWith(MockitoExtension.class)
class TenantInfoServiceImplTest {

    @BeforeEach
    void initializeMybatisMetadata() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), "tenant-test"),
                TenantInfo.class);
    }

    @Mock
    private TenantInfoRepository tenantInfoRepository;

    @Mock
    private ApiRepository apiRepository;

    @Mock
    private ApiHeaderRepository apiHeaderRepository;

    @Mock
    private ApiRequestFieldRepository apiRequestFieldRepository;

    @Mock
    private ApiResponseFieldRepository apiResponseFieldRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private ApplicationCryptoRepository applicationCryptoRepository;

    @Mock
    private ApplicationSignatureRepository applicationSignatureRepository;

    @Mock
    private DataMappingRepository dataMappingRepository;

    @Mock
    private EnvironmentVariableRepository environmentVariableRepository;

    @Mock
    private FieldMappingRepository fieldMappingRepository;

    @Mock
    private IpAccessRuleRepository ipAccessRuleRepository;

    @Mock
    private PerformanceMetricRepository performanceMetricRepository;

    @Mock
    private TransformTaskRepository transformTaskRepository;

    private TenantInfoServiceImpl newService() {
        return new TenantInfoServiceImpl(tenantInfoRepository, apiRepository, apiHeaderRepository,
                apiRequestFieldRepository, apiResponseFieldRepository, applicationRepository,
                applicationCryptoRepository, applicationSignatureRepository, dataMappingRepository,
                environmentVariableRepository, fieldMappingRepository, ipAccessRuleRepository,
                performanceMetricRepository, transformTaskRepository);
    }

    private TenantInfo existingTenant(Long id, String tenantId) {
        return new TenantInfo().setId(id).setTenantId(tenantId).setName("生产租户");
    }

    /**
     * 创建同名租户ID必须被拦截，且不允许落到写入。
     */
    @Test
    void rejectsDuplicateTenantIdOnSave() {
        when(tenantInfoRepository.count(any())).thenReturn(1L);

        TenantInfoSaveDTO request = new TenantInfoSaveDTO();
        request.setTenantId("prod");
        request.setName("新租户");

        assertThatThrownBy(() -> newService().save(request))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("已存在");

        verify(tenantInfoRepository, never()).save(any(TenantInfo.class));
    }

    /**
     * 保存前去除首尾空白并回写，防止“ prod”绕过唯一性校验产生第二个同名租户ID。
     */
    @Test
    void normalizesTenantIdAndNameBeforeSave() {
        when(tenantInfoRepository.count(any())).thenReturn(0L);
        when(tenantInfoRepository.save(any(TenantInfo.class))).thenReturn(true);

        TenantInfoSaveDTO request = new TenantInfoSaveDTO();
        request.setTenantId("  prod  ");
        request.setName("  生产租户  ");

        boolean saved = newService().save(request);

        assertThat(saved).isTrue();
        ArgumentCaptor<TenantInfo> captor = ArgumentCaptor.forClass(TenantInfo.class);
        verify(tenantInfoRepository).save(captor.capture());
        assertThat(captor.getValue().getTenantId()).isEqualTo("prod");
        assertThat(captor.getValue().getName()).isEqualTo("生产租户");
    }

    /**
     * 更新时禁止修改租户ID：租户ID是全链路数据关联键，无论目标ID是否存在都不允许变更。
     */
    @Test
    void rejectsTenantIdChangeOnUpdate() {
        when(tenantInfoRepository.getById(1L)).thenReturn(existingTenant(1L, "prod-a"));

        TenantInfoUpdateDTO request = new TenantInfoUpdateDTO();
        request.setId(1L);
        request.setTenantId("prod-b");
        request.setName("生产租户");

        assertThatThrownBy(() -> newService().updateById(request))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("不允许修改");

        verify(tenantInfoRepository, never()).update(any(TenantInfo.class), any());
    }

    /**
     * 租户ID未变化时允许通过，且转换出的实体tenantId保持null，UPDATE语句不得触碰tenant_id列。
     */
    @Test
    void allowsUnchangedTenantIdOnUpdate() {
        when(tenantInfoRepository.getById(1L)).thenReturn(existingTenant(1L, "prod-a"));
        when(tenantInfoRepository.update(any(TenantInfo.class), any())).thenReturn(true);

        TenantInfoUpdateDTO request = new TenantInfoUpdateDTO();
        request.setId(1L);
        request.setTenantId("prod-a");
        request.setName("生产租户改名");

        boolean updated = newService().updateById(request);

        assertThat(updated).isTrue();
        ArgumentCaptor<TenantInfo> captor = ArgumentCaptor.forClass(TenantInfo.class);
        verify(tenantInfoRepository).update(captor.capture(), any());
        assertThat(captor.getValue().getTenantId()).isNull();
        assertThat(captor.getValue().getName()).isEqualTo("生产租户改名");
        verify(tenantInfoRepository, never()).count(any());
    }

    /**
     * 更新不存在的租户必须被拦截。
     */
    @Test
    void rejectsUpdateToMissingTenant() {
        when(tenantInfoRepository.getById(99L)).thenReturn(null);

        TenantInfoUpdateDTO request = new TenantInfoUpdateDTO();
        request.setId(99L);
        request.setTenantId("prod");
        request.setName("任意");

        assertThatThrownBy(() -> newService().updateById(request))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("不存在");
    }

    /**
     * MASTER 是登录初始化与租户目录的保底租户，删除必须被硬拦截，
     * 且不允许触发任何按 tenantId 的级联删除。
     */
    @Test
    void blocksDeleteOfMasterTenant() {
        when(tenantInfoRepository.getById(1L)).thenReturn(existingTenant(1L, "master"));

        assertThatThrownBy(() -> newService().deleteById(1L))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("MASTER");

        verify(apiRepository, never()).deleteByTenantId(anyString());
        verify(applicationRepository, never()).deleteByTenantId(anyString());
        verify(transformTaskRepository, never()).deleteByTenantId(anyString());
        verify(tenantInfoRepository, never()).deleteByTenantId(anyString());
    }

    /**
     * 同一租户ID存在多条记录时（历史脏数据），删除必须被拦截，
     * 且不允许触发任何按 tenantId 的级联删除。
     */
    @Test
    void blocksDeleteWhenDuplicateTenantIdsExist() {
        when(tenantInfoRepository.getById(2L)).thenReturn(existingTenant(2L, "prod"));
        when(tenantInfoRepository.count(any())).thenReturn(2L);

        assertThatThrownBy(() -> newService().deleteById(2L))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("重复记录");

        verify(apiRepository, never()).deleteByTenantId(anyString());
        verify(applicationRepository, never()).deleteByTenantId(anyString());
        verify(transformTaskRepository, never()).deleteByTenantId(anyString());
        verify(tenantInfoRepository, never()).deleteByTenantId(anyString());
    }

    /**
     * 租户ID唯一时允许删除，并完整执行级联删除。
     */
    @Test
    void deletesCascadeForUniqueTenant() {
        when(tenantInfoRepository.getById(1L)).thenReturn(existingTenant(1L, "prod"));
        when(tenantInfoRepository.count(any())).thenReturn(1L);
        when(tenantInfoRepository.deleteByTenantId("prod")).thenReturn(true);

        boolean deleted = newService().deleteById(1L);

        assertThat(deleted).isTrue();
        verify(apiHeaderRepository).deleteByTenantId("prod");
        verify(apiRequestFieldRepository).deleteByTenantId("prod");
        verify(apiResponseFieldRepository).deleteByTenantId("prod");
        verify(apiRepository).deleteByTenantId("prod");
        verify(applicationRepository).deleteByTenantId("prod");
        verify(applicationCryptoRepository).deleteByTenantId("prod");
        verify(applicationSignatureRepository).deleteByTenantId("prod");
        verify(dataMappingRepository).deleteByTenantId("prod");
        verify(environmentVariableRepository).deleteByTenantId("prod");
        verify(fieldMappingRepository).deleteByTenantId("prod");
        verify(ipAccessRuleRepository).deleteByTenantId("prod");
        verify(performanceMetricRepository).deleteByTenantId("prod");
        verify(transformTaskRepository).deleteByTenantId("prod");
        verify(tenantInfoRepository).deleteByTenantId("prod");
    }

}
