package org.apollo.data.gateway.domain.service.task;

import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskDailyStats;
import org.apollo.data.gateway.infrastructure.mapper.TransformTaskDailyStatsMapper;
import org.apollo.data.gateway.application.service.task.TransformTaskDailyStatsRepository;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Repository;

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

}
