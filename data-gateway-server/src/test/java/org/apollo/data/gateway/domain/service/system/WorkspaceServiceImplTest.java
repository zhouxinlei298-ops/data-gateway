package org.apollo.data.gateway.domain.service.system;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.apollo.data.gateway.domain.model.vo.system.WorkspaceDailyStatsDimensionVO;
import org.apollo.data.gateway.domain.model.vo.system.WorkspaceTransformTaskStatsVO;
import org.apollo.data.gateway.domain.model.vo.system.WorkspaceVO;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ModelRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskDailyStatsRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskDailyStats;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.ArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkspaceServiceImplTest {

    @Mock
    private ModelRepository modelRepository;
    @Mock
    private ApplicationRepository applicationRepository;
    @Mock
    private ApiRepository apiRepository;
    @Mock
    private TransformTaskRepository transformTaskRepository;
    @Mock
    private TransformTaskDailyStatsRepository transformTaskDailyStatsRepository;

    private WorkspaceServiceImpl workspaceService;

    @BeforeEach
    void setUp() {
        // 注册 Lambda 列缓存，使 LambdaQueryWrapper#getSqlSegment 可在纯单测中解析列名
        com.baomidou.mybatisplus.core.metadata.TableInfoHelper.initTableInfo(
                new org.apache.ibatis.builder.MapperBuilderAssistant(
                        new com.baomidou.mybatisplus.core.MybatisConfiguration(), ""),
                org.apollo.data.gateway.infrastructure.entity.task.TransformTaskDailyStats.class);
        workspaceService = new WorkspaceServiceImpl(modelRepository, applicationRepository, apiRepository,
                transformTaskRepository, transformTaskDailyStatsRepository);
    }

    @Test
    void getCountOnlyIncludesBasicWorkspaceCounts() {
        when(modelRepository.count()).thenReturn(3L);
        when(applicationRepository.count()).thenReturn(4L);
        when(apiRepository.count()).thenReturn(5L);
        when(transformTaskRepository.count()).thenReturn(6L);

        WorkspaceVO count = workspaceService.getCount();

        assertThat(count.getApiModelCount()).isEqualTo(3L);
        assertThat(count.getAppCount()).isEqualTo(4L);
        assertThat(count.getApiCount()).isEqualTo(5L);
        assertThat(count.getTaskCount()).isEqualTo(6L);
        org.mockito.Mockito.verifyNoInteractions(transformTaskDailyStatsRepository);
    }

    @Test
    void getTransformTaskMonthStatsIncludesCurrentMonthTransformTaskDailyStats() {
        when(transformTaskDailyStatsRepository.list(any(Wrapper.class))).thenReturn(new ArrayList<>(List.of(
                stats("task-a", "清洗客户", "app-01", 18, 15, 3, 540L, 90L, 20L),
                stats("task-b", "同步订单", "app-02", 17, 14, 3, 510L, 120L, 30L),
                stats("task-c", "推送库存", "app-03", 16, 15, 1, 320L, 80L, 8L),
                stats("task-d", "校验会员", "app-04", 15, 14, 1, 300L, 60L, 10L),
                stats("task-e", "同步地址", "app-05", 14, 12, 2, 350L, 70L, 12L),
                stats("task-f", "推送积分", "app-06", 13, 11, 2, 390L, 75L, 18L),
                stats("task-g", "同步发票", "app-07", 12, 10, 2, 360L, 72L, 16L),
                stats("task-h", "校验价格", "app-08", 11, 10, 1, 220L, 45L, 9L),
                stats("task-i", "同步商品", "app-09", 10, 9, 1, 210L, 42L, 8L),
                stats("task-j", "同步门店", "app-10", 9, 8, 1, 180L, 40L, 7L),
                stats("task-k", "推送优惠", "app-11", 8, 7, 1, 160L, 36L, 6L),
                stats("task-l", "同步标签", "app-12", 7, 6, 1, 140L, 32L, 5L)
        )));
        when(applicationRepository.list(any(Wrapper.class))).thenReturn(new ArrayList<>(List.of(
                application("app-01", "订单中心"),
                application("app-02", "库存系统"),
                application("app-03", "客户平台"),
                application("app-04", "会员系统"),
                application("app-05", "地址中心"),
                application("app-06", "积分平台"),
                application("app-07", "发票系统"),
                application("app-08", "价格中心"),
                application("app-09", "商品中心"),
                application("app-10", "门店系统"),
                application("app-11", "营销平台"),
                application("app-12", "标签中心")
        )));

        WorkspaceTransformTaskStatsVO count = workspaceService.getTransformTaskMonthStats(null);

        assertThat(count.getMonthTotalCount()).isEqualTo(150L);
        assertThat(count.getMonthSuccessCount()).isEqualTo(131L);
        assertThat(count.getMonthFailedCount()).isEqualTo(19L);
        assertThat(count.getMonthAvgDuration()).isEqualTo(25L);
        assertThat(count.getMonthMaxDuration()).isEqualTo(120L);
        assertThat(count.getMonthMinDuration()).isEqualTo(5L);
        assertThat(count.getMonthSuccessRate()).isEqualByComparingTo(new BigDecimal("87.33"));
        assertThat(count.getMonthTaskStats()).extracting(WorkspaceDailyStatsDimensionVO::getName)
                .containsExactly("清洗客户", "同步订单", "推送库存", "校验会员", "同步地址", "推送积分", "同步发票", "校验价格", "同步商品", "同步门店");
        assertThat(count.getMonthTaskStats()).extracting(WorkspaceDailyStatsDimensionVO::getTotalCount)
                .containsExactly(18L, 17L, 16L, 15L, 14L, 13L, 12L, 11L, 10L, 9L);
        assertThat(count.getMonthAppStats()).extracting(WorkspaceDailyStatsDimensionVO::getName)
                .containsExactly("订单中心", "库存系统", "客户平台", "会员系统", "地址中心", "积分平台", "发票系统", "价格中心", "商品中心", "门店系统", "其他");
        assertThat(count.getMonthAppStats()).extracting(WorkspaceDailyStatsDimensionVO::getTotalCount)
                .containsExactly(18L, 17L, 16L, 15L, 14L, 13L, 12L, 11L, 10L, 9L, 15L);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<LambdaQueryWrapper<TransformTaskDailyStats>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        org.mockito.Mockito.verify(transformTaskDailyStatsRepository).list(captor.capture());
        // 触发 MP 惰性参数绑定（between 的 formatParam 在 getSqlSegment 时才写入 paramNameValuePairs）
        captor.getValue().getSqlSegment();
        assertThat(captor.getValue().getParamNameValuePairs())
                .containsValue(LocalDate.now().withDayOfMonth(1))
                .containsValue(LocalDate.now());
    }

    @Test
    void getTransformTaskMonthStatsBySpecifiedMonthCoversFullMonthRange() {
        when(transformTaskDailyStatsRepository.list(any(Wrapper.class))).thenReturn(new ArrayList<>());

        workspaceService.getTransformTaskMonthStats("2025-05");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<LambdaQueryWrapper<TransformTaskDailyStats>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        org.mockito.Mockito.verify(transformTaskDailyStatsRepository).list(captor.capture());
        captor.getValue().getSqlSegment();
        assertThat(captor.getValue().getParamNameValuePairs())
                .containsValue(LocalDate.of(2025, 5, 1))
                .containsValue(LocalDate.of(2025, 5, 31));
    }

    private TransformTaskDailyStats stats(String taskId,
                                          String taskName,
                                          String appId,
                                          Integer totalCount,
                                          Integer successCount,
                                          Integer failedCount,
                                          Long totalDuration,
                                          Long maxDuration,
                                          Long minDuration) {
        return new TransformTaskDailyStats()
                .setTaskId(taskId)
                .setTaskName(taskName)
                .setTargetAppId(appId)
                .setTotalCount(totalCount)
                .setSuccessCount(successCount)
                .setFailedCount(failedCount)
                .setTotalDuration(totalDuration)
                .setAvgDuration(totalDuration / totalCount)
                .setMaxDuration(maxDuration)
                .setMinDuration(minDuration);
    }

    private Application application(String appId, String appName) {
        return new Application()
                .setAppId(appId)
                .setAppName(appName);
    }
}
