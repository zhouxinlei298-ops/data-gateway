package org.apollo.data.gateway.domain.service.application;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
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
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
}
