package org.apollo.data.gateway.domain.service.system;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import org.apollo.data.gateway.application.service.task.TransformTaskDailyStatsRepository;
import org.apollo.data.gateway.application.service.system.WorkspaceService;
import org.apollo.data.gateway.domain.model.vo.system.WorkspaceDailyStatsDimensionVO;
import org.apollo.data.gateway.domain.model.vo.system.WorkspaceDailyTrendVO;
import org.apollo.data.gateway.domain.model.vo.system.WorkspaceTransformTaskStatsVO;
import org.apollo.data.gateway.domain.model.vo.system.WorkspaceVO;
import org.apollo.data.gateway.domain.repository.api.ApiModelRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskDailyStats;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * description: 工作台 服务实现类
 *
 * @author zhouxinlei
 * @since 2024-04-16 10:20:22
 */
@Service
@RequiredArgsConstructor
public class WorkspaceServiceImpl implements WorkspaceService {

    private static final int DIMENSION_LIMIT = 10;
    private static final String OTHER_DIMENSION_CODE = "other";
    private static final String OTHER_DIMENSION_NAME = "其他";

    private final ApiModelRepository apiModelRepository;
    private final ApplicationRepository applicationRepository;
    private final ApiRepository apiRepository;
    private final TransformTaskRepository transformTaskRepository;
    private final TransformTaskDailyStatsRepository transformTaskDailyStatsRepository;

    @Override
    public WorkspaceVO getCount() {
        WorkspaceVO workspaceVo = new WorkspaceVO();
        long apiModelCount = apiModelRepository.count();
        workspaceVo.setApiModelCount(apiModelCount);
        long appCount = applicationRepository.count();
        workspaceVo.setAppCount(appCount);
        long apiCount = apiRepository.count();
        workspaceVo.setApiCount(apiCount);
        long taskCount = transformTaskRepository.count();
        workspaceVo.setTaskCount(taskCount);
        return workspaceVo;
    }

    @Override
    public WorkspaceTransformTaskStatsVO getTransformTaskMonthStats(String month) {
        YearMonth yearMonth = parseYearMonth(month);
        LocalDate startDate = yearMonth.atDay(1);
        LocalDate today = LocalDate.now();
        LocalDate endDate = yearMonth.isBefore(YearMonth.from(today)) ? yearMonth.atEndOfMonth() : today;
        LambdaQueryWrapper<TransformTaskDailyStats> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.between(TransformTaskDailyStats::getStatDate, startDate, endDate);
        List<TransformTaskDailyStats> monthStats = transformTaskDailyStatsRepository.list(queryWrapper);
        monthStats.removeIf(stats -> stats.getStatDate() != null && stats.getStatDate().isAfter(endDate));
        StatsAccumulator total = new StatsAccumulator();
        monthStats.forEach(total::add);
        Map<String, String> targetAppNameMap = queryTargetAppNameMap(monthStats);

        return new WorkspaceTransformTaskStatsVO()
                .setMonthTotalCount(total.getTotalCount())
                .setMonthSuccessCount(total.getSuccessCount())
                .setMonthFailedCount(total.getFailedCount())
                .setMonthAvgDuration(total.avgDuration())
                .setMonthMaxDuration(total.getMaxDuration())
                .setMonthMinDuration(total.getMinDuration())
                .setMonthSuccessRate(total.successRate())
                .setMonthDailyTrend(groupDailyTrend(monthStats, startDate, endDate))
                .setMonthTaskStats(groupStats(monthStats, TransformTaskDailyStats::getTaskId,
                        TransformTaskDailyStats::getTaskName))
                .setMonthAppStats(groupStatsWithOther(monthStats, TransformTaskDailyStats::getTargetAppId,
                        stats -> firstNotBlank(targetAppNameMap.get(stats.getTargetAppId()), stats.getTargetAppId())));
    }

    private List<WorkspaceDailyTrendVO> groupDailyTrend(List<TransformTaskDailyStats> statsList,
                                                       LocalDate startDate, LocalDate endDate) {
        TreeMap<LocalDate, StatsAccumulator> dailyMap = new TreeMap<>();
        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            dailyMap.put(date, new StatsAccumulator().setCode(date.toString()).setName(date.toString()));
        }
        statsList.forEach(stats -> {
            if (stats.getStatDate() == null) {
                return;
            }
            StatsAccumulator accumulator = dailyMap.computeIfAbsent(stats.getStatDate(),
                    date -> new StatsAccumulator().setCode(date.toString()).setName(date.toString()));
            accumulator.add(stats);
        });
        return dailyMap.entrySet().stream()
                .map(entry -> new WorkspaceDailyTrendVO()
                        .setDate(entry.getKey())
                        .setTotalCount(entry.getValue().getTotalCount())
                        .setSuccessCount(entry.getValue().getSuccessCount())
                        .setFailedCount(entry.getValue().getFailedCount()))
                .toList();
    }

    private YearMonth parseYearMonth(String month) {
        if (month == null || month.isBlank()) {
            return YearMonth.now();
        }
        try {
            return YearMonth.parse(month.trim());
        } catch (Exception e) {
            return YearMonth.now();
        }
    }

    private Map<String, String> queryTargetAppNameMap(List<TransformTaskDailyStats> statsList) {
        List<String> appIds = statsList.stream()
                .map(TransformTaskDailyStats::getTargetAppId)
                .filter(appId -> appId != null && !appId.isBlank())
                .distinct()
                .toList();
        if (appIds.isEmpty()) {
            return Map.of();
        }
        QueryWrapper<Application> queryWrapper = new QueryWrapper<>();
        queryWrapper.in("app_id", appIds);
        List<Application> applications = applicationRepository.list(queryWrapper);
        if (applications == null || applications.isEmpty()) {
            return Map.of();
        }
        return applications.stream()
                .collect(Collectors.toMap(Application::getAppId,
                        application -> firstNotBlank(application.getAppName(), application.getAppId()),
                        (left, right) -> left));
    }

    private List<WorkspaceDailyStatsDimensionVO> groupStats(List<TransformTaskDailyStats> statsList,
                                                            Function<TransformTaskDailyStats, String> codeGetter,
                                                            Function<TransformTaskDailyStats, String> nameGetter) {
        return groupAccumulators(statsList, codeGetter, nameGetter).stream()
                .limit(DIMENSION_LIMIT)
                .map(StatsAccumulator::toDimensionVO)
                .toList();
    }

    private List<WorkspaceDailyStatsDimensionVO> groupStatsWithOther(List<TransformTaskDailyStats> statsList,
                                                                      Function<TransformTaskDailyStats, String> codeGetter,
                                                                      Function<TransformTaskDailyStats, String> nameGetter) {
        List<StatsAccumulator> sortedStats = groupAccumulators(statsList, codeGetter, nameGetter);
        if (sortedStats.size() <= DIMENSION_LIMIT) {
            return sortedStats.stream().map(StatsAccumulator::toDimensionVO).toList();
        }
        List<WorkspaceDailyStatsDimensionVO> result = sortedStats.stream()
                .limit(DIMENSION_LIMIT)
                .map(StatsAccumulator::toDimensionVO)
                .collect(Collectors.toCollection(java.util.ArrayList::new));
        StatsAccumulator other = new StatsAccumulator().setCode(OTHER_DIMENSION_CODE).setName(OTHER_DIMENSION_NAME);
        sortedStats.stream().skip(DIMENSION_LIMIT).forEach(other::add);
        result.add(other.toDimensionVO());
        return result;
    }

    private List<StatsAccumulator> groupAccumulators(List<TransformTaskDailyStats> statsList,
                                                     Function<TransformTaskDailyStats, String> codeGetter,
                                                     Function<TransformTaskDailyStats, String> nameGetter) {
        Map<String, StatsAccumulator> accumulatorMap = new LinkedHashMap<>();
        statsList.forEach(stats -> {
            String code = firstNotBlank(codeGetter.apply(stats), nameGetter.apply(stats), "unknown");
            StatsAccumulator accumulator = accumulatorMap.computeIfAbsent(code,
                    key -> new StatsAccumulator().setCode(key).setName(firstNotBlank(nameGetter.apply(stats), key)));
            accumulator.add(stats);
        });
        return accumulatorMap.values().stream()
                .sorted(Comparator.comparing(StatsAccumulator::getTotalCount).reversed())
                .toList();
    }

    private String firstNotBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    private static class StatsAccumulator {

        private String code;
        private String name;
        private long totalCount;
        private long successCount;
        private long failedCount;
        private long totalDuration;
        private Long maxDuration;
        private Long minDuration;

        StatsAccumulator setCode(String code) {
            this.code = code;
            return this;
        }

        StatsAccumulator setName(String name) {
            this.name = name;
            return this;
        }

        void add(TransformTaskDailyStats stats) {
            long currentTotalCount = valueOf(stats.getTotalCount());
            totalCount += currentTotalCount;
            successCount += valueOf(stats.getSuccessCount());
            failedCount += valueOf(stats.getFailedCount());
            totalDuration += durationOf(stats, currentTotalCount);
            maxDuration = max(maxDuration, stats.getMaxDuration());
            minDuration = min(minDuration, stats.getMinDuration());
        }

        void add(StatsAccumulator stats) {
            totalCount += stats.getTotalCount();
            successCount += stats.getSuccessCount();
            failedCount += stats.getFailedCount();
            totalDuration += stats.totalDuration;
            maxDuration = max(maxDuration, stats.getMaxDuration());
            minDuration = min(minDuration, stats.getMinDuration());
        }

        long getTotalCount() {
            return totalCount;
        }

        long getSuccessCount() {
            return successCount;
        }

        long getFailedCount() {
            return failedCount;
        }

        Long getMaxDuration() {
            return maxDuration == null ? 0L : maxDuration;
        }

        Long getMinDuration() {
            return minDuration == null ? 0L : minDuration;
        }

        Long avgDuration() {
            if (totalCount == 0) {
                return 0L;
            }
            return BigDecimal.valueOf(totalDuration)
                    .divide(BigDecimal.valueOf(totalCount), 0, RoundingMode.HALF_UP)
                    .longValue();
        }

        BigDecimal successRate() {
            if (totalCount == 0) {
                return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            }
            return BigDecimal.valueOf(successCount)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(totalCount), 2, RoundingMode.HALF_UP);
        }

        WorkspaceDailyStatsDimensionVO toDimensionVO() {
            return new WorkspaceDailyStatsDimensionVO()
                    .setCode(code)
                    .setName(name)
                    .setTotalCount(totalCount)
                    .setSuccessCount(successCount)
                    .setFailedCount(failedCount)
                    .setAvgDuration(avgDuration())
                    .setMaxDuration(getMaxDuration())
                    .setMinDuration(getMinDuration())
                    .setSuccessRate(successRate());
        }

        private long valueOf(Integer value) {
            return value == null ? 0L : value.longValue();
        }

        private long durationOf(TransformTaskDailyStats stats, long currentTotalCount) {
            if (stats.getTotalDuration() != null) {
                return stats.getTotalDuration();
            }
            if (stats.getAvgDuration() == null) {
                return 0L;
            }
            return stats.getAvgDuration() * currentTotalCount;
        }

        private Long max(Long current, Long candidate) {
            if (candidate == null) {
                return current;
            }
            return current == null ? candidate : Math.max(current, candidate);
        }

        private Long min(Long current, Long candidate) {
            if (candidate == null) {
                return current;
            }
            return current == null ? candidate : Math.min(current, candidate);
        }
    }
}
