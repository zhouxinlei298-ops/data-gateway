package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskDailyStats;

/**
 * <p>
 * 数据转换任务每日统计 Mapper 接口
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-04-19 10:53:57
 */
@Mapper
public interface TransformTaskDailyStatsMapper extends BaseMapper<TransformTaskDailyStats> {

    void upsertDailyStats(TransformTaskDailyStats stats);
}
