package org.apollo.data.gateway.infrastructure.repository.task;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.task.TransformTaskDailyStatsRepository;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskDailyStatsSummaryVO;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskDailyStats;
import org.apollo.data.gateway.infrastructure.mapper.TransformTaskDailyStatsMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * <p>
 * 数据转换任务每日统计 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-04-19 10:53:57
 */
@Repository
public class TransformTaskDailyStatsRepositoryImpl extends ServiceImpl<TransformTaskDailyStatsMapper, TransformTaskDailyStats> implements TransformTaskDailyStatsRepository {

    @Override
    public List<LocalDate> listDistinctStatDates() {
        QueryWrapper<TransformTaskDailyStats> queryWrapper = new QueryWrapper<>();
        queryWrapper.select("DISTINCT stat_date");
        queryWrapper.lambda().isNotNull(TransformTaskDailyStats::getStatDate);
        queryWrapper.lambda().orderByDesc(TransformTaskDailyStats::getStatDate);
        return list(queryWrapper)
                .stream()
                .map(TransformTaskDailyStats::getStatDate)
                .filter(Objects::nonNull)
                .toList();
    }

    @Override
    public TransformTaskDailyStatsSummaryVO selectSummaryTotals() {
        return baseMapper.selectSummaryTotals();
    }
}
