package org.apollo.data.gateway.domain.service.application;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationDTO;
import org.apollo.data.gateway.infrastructure.framework.enums.ImportModeEnum;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationCrypto;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignature;
import org.apollo.data.gateway.infrastructure.entity.application.EnvironmentVariable;
import org.apollo.data.gateway.infrastructure.entity.system.IpAccessRule;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationUpdateDTO;
import org.apollo.data.gateway.domain.repository.application.ApplicationCryptoRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationSignatureRepository;
import org.apollo.data.gateway.domain.repository.application.EnvironmentVariableRepository;
import org.apollo.data.gateway.domain.repository.system.IpAccessRuleRepository;
import org.apollo.data.gateway.domain.repository.system.SegmentSequenceRepository;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.times;

/**
 * 应用管理服务单元测试：覆盖 2-3 HI-2 的 appId 不可变校验与提交后缓存失效。
 */
class ApplicationServiceImplTest {

    @BeforeEach
    void setUpTableInfo() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), "application-test"),
                Application.class);
    }

    @AfterEach
    void clearTransactionSynchronization() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
        RequestLocalContextHolder.remove();
    }

    private static ApplicationServiceImpl service(ApplicationRepository applicationRepository) {
        return new ApplicationServiceImpl(applicationRepository,
                mock(ApplicationCryptoRepository.class),
                mock(ApplicationSignatureRepository.class),
                mock(EnvironmentVariableRepository.class),
                mock(IpAccessRuleRepository.class),
                mock(SegmentSequenceRepository.class));
    }

    @Test
    void updateRejectsAppIdChange() {
        ApplicationRepository applicationRepository = mock(ApplicationRepository.class);
        when(applicationRepository.getById(1L)).thenReturn(new Application().setId(1L)
                .setAppId("old-app").setAppType("SOURCE_APP").setTenantId("tenant-1"));
        ApplicationServiceImpl service = service(applicationRepository);

        ApplicationUpdateDTO updateDto = new ApplicationUpdateDTO()
                .setId(1L)
                .setAppId("new-app")
                .setAppType("SOURCE_APP");

        assertThatThrownBy(() -> service.updateById(updateDto))
                .hasMessageContaining("应用ID不允许修改");
        verify(applicationRepository, never()).update(any(Application.class), any());
    }

    @Test
    void updateEvictsCacheOnlyAfterCommit() {
        ApplicationRepository applicationRepository = mock(ApplicationRepository.class);
        when(applicationRepository.getById(1L)).thenReturn(new Application().setId(1L)
                .setAppId("app-1").setAppType("SOURCE_APP").setTenantId("tenant-1"));
        when(applicationRepository.update(any(Application.class), any())).thenReturn(true);
        TransactionSynchronizationManager.initSynchronization();
        ApplicationServiceImpl service = service(applicationRepository);

        boolean updated = service.updateById(new ApplicationUpdateDTO()
                .setId(1L)
                .setAppId("app-1")
                .setAppType("SOURCE_APP"));

        assertThat(updated).isTrue();
        // 事务活动期间只在提交后清理，事务内不得立即清缓存
        verify(applicationRepository, never()).clearApplicationCache(any(), any());
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(TransactionSynchronization::afterCommit);
        verify(applicationRepository).clearApplicationCache("tenant-1", "app-1");
    }

    @Test
    void deleteEvictsCacheOnlyAfterCommit() {
        ApplicationRepository applicationRepository = mock(ApplicationRepository.class);
        when(applicationRepository.getById(2L)).thenReturn(new Application().setId(2L)
                .setAppId("app-2").setAppType("TARGET_APP").setTenantId("tenant-9"));
        when(applicationRepository.removeById(2L)).thenReturn(true);
        TransactionSynchronizationManager.initSynchronization();
        ApplicationServiceImpl service = service(applicationRepository);

        boolean removed = service.deleteById(2L);

        assertThat(removed).isTrue();
        verify(applicationRepository, never()).clearApplicationCache(any(), any());
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(TransactionSynchronization::afterCommit);
        verify(applicationRepository).clearApplicationCache("tenant-9", "app-2");
    }

    @Test
    void exportDataBatchesSubConfigQueriesByAppIds() throws IOException {
        // 3-1 ME-3：导出时四类子配置各按 appId 集合做一次 IN 批量查询
        ApplicationCryptoRepository cryptoRepository = mock(ApplicationCryptoRepository.class);
        ApplicationSignatureRepository signatureRepository = mock(ApplicationSignatureRepository.class);
        EnvironmentVariableRepository environmentVariableRepository = mock(EnvironmentVariableRepository.class);
        IpAccessRuleRepository ipAccessRuleRepository = mock(IpAccessRuleRepository.class);
        ApplicationRepository applicationRepository = mock(ApplicationRepository.class);
        ApplicationServiceImpl service = new ApplicationServiceImpl(applicationRepository,
                cryptoRepository, signatureRepository, environmentVariableRepository, ipAccessRuleRepository,
                mock(SegmentSequenceRepository.class));

        when(applicationRepository.list(any(Wrapper.class))).thenReturn(List.of(
                new Application().setId(1L).setAppId("app-1").setAppName("应用一"),
                new Application().setId(2L).setAppId("app-2").setAppName("应用二")));
        when(cryptoRepository.list(any(Wrapper.class))).thenReturn(List.of(
                new ApplicationCrypto().setAppId("app-1").setCryptoType("SM4")));
        when(signatureRepository.list(any(Wrapper.class))).thenReturn(List.of(
                new ApplicationSignature().setAppId("app-1").setAppSecret("raw-secret")));
        when(environmentVariableRepository.list(any(Wrapper.class))).thenReturn(List.of(
                new EnvironmentVariable().setAppId("app-2").setVariableKey("k1")));
        when(ipAccessRuleRepository.list(any(Wrapper.class))).thenReturn(List.of(
                new IpAccessRule().setAppId("app-1").setCidrIp("10.0.0.1")));

        MockHttpServletResponse response = new MockHttpServletResponse();
        service.exportData(new ApplicationDTO(), response);

        // 每类仓储仅一次批量查询，旧的逐应用查询方法不得再被调用
        verify(cryptoRepository, times(1)).list(any(Wrapper.class));
        verify(signatureRepository, times(1)).list(any(Wrapper.class));
        verify(environmentVariableRepository, times(1)).list(any(Wrapper.class));
        verify(ipAccessRuleRepository, times(1)).list(any(Wrapper.class));
        verify(cryptoRepository, never()).getByAppId(anyString());
        verify(signatureRepository, never()).getByAppId(anyString());
        verify(environmentVariableRepository, never()).listByAppId(anyString());
        verify(ipAccessRuleRepository, never()).listByAppId(anyString());

        // 行为等价：导出结果包含应用、子配置与脱敏后的密钥
        String json = response.getContentAsString(StandardCharsets.UTF_8);
        assertThat(json)
                .contains("app-1", "app-2")
                .contains("SM4")
                .contains("k1")
                .contains("10.0.0.1")
                .contains(ApplicationSignatureSecretMasker.MASKED_SECRET);
    }

    @Test
    void importCoverQueriesExistingApplicationsOncePerBatch() throws IOException {
        // 3-1 ME-3：覆盖导入时现有应用只做一次 IN 批量查询
        ApplicationRepository applicationRepository = mock(ApplicationRepository.class);
        ApplicationServiceImpl service = service(applicationRepository);
        RequestLocalContextHolder.setTenantId("tenant-1");
        when(applicationRepository.list(any(Wrapper.class))).thenReturn(List.of(
                new Application().setId(10L).setAppId("app-1").setTenantId("tenant-1"),
                new Application().setId(20L).setAppId("app-2").setTenantId("tenant-1")));
        String json = "[" +
                "{\"appId\":\"app-1\",\"appName\":\"应用一\",\"appType\":\"SOURCE_APP\"}," +
                "{\"appId\":\"app-2\",\"appName\":\"应用二\",\"appType\":\"TARGET_APP\"}," +
                "{\"appId\":\"app-3\",\"appName\":\"应用三\",\"appType\":\"SOURCE_APP\"}" +
                "]";
        MockMultipartFile file = new MockMultipartFile(
                "file", "applications.json", "application/json", json.getBytes(StandardCharsets.UTF_8));

        Integer imported = service.importExcel(file, ImportModeEnum.UPDATE_COVER.getCode(), Boolean.FALSE);

        assertThat(imported).isEqualTo(3);
        verify(applicationRepository, times(1)).list(any(Wrapper.class));
        verify(applicationRepository, never()).getOne(any());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Application>> saveCaptor = ArgumentCaptor.forClass(List.class);
        verify(applicationRepository).saveBatch(saveCaptor.capture());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Application>> updateCaptor = ArgumentCaptor.forClass(List.class);
        verify(applicationRepository).updateBatchById(updateCaptor.capture());
        // 新应用走 saveBatch，已存在应用带上原 ID 走 updateBatchById
        assertThat(saveCaptor.getValue())
                .extracting(Application::getAppId)
                .containsExactly("app-3");
        assertThat(updateCaptor.getValue())
                .extracting(Application::getAppId, Application::getId)
                .containsExactly(tuple("app-1", 10L), tuple("app-2", 20L));
    }
}
