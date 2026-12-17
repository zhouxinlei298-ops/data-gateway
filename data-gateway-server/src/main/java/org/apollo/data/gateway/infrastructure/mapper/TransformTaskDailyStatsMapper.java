package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskDailyStatsSummaryVO;
import org.apache.ibatis.annotations.Select;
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

    /**
     * 跨租户汇总任务执行累计次数（供平台总览统计使用，跳过租户过滤）。
     *
     * @return 请求/成功/失败累计次数
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT COALESCE(SUM(total_count), 0) AS totalCount, "
            + "COALESCE(SUM(success_count), 0) AS successCount, "
            + "COALESCE(SUM(failed_count), 0) AS failedCount, "
            + "COUNT(DISTINCT task_id) AS taskCount, "
            + "COUNT(DISTINCT source_app_id) AS sourceAppCount, "
            + "MAX(stat_date) AS lastStatDate "
            + "FROM sys_transform_task_daily_stats")
    TransformTaskDailyStatsSummaryVO selectSummaryTotals();
}
