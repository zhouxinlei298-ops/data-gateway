package org.apollo.data.gateway.domain.repository.task;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskDailyStatsSummaryVO;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskDailyStats;

import java.time.LocalDate;
import java.util.List;

/**
 * <p>
 * 数据转换任务每日统计 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-04-19 10:53:57
 */
public interface TransformTaskDailyStatsRepository extends IService<TransformTaskDailyStats> {

    /**
     * 查询每日统计中存在数据的统计日期集合。
     *
     * @return 去重后的统计日期集合
     */
    List<LocalDate> listDistinctStatDates();

    /**
     * 跨租户汇总任务执行累计次数（跳过租户过滤）。
     *
     * @return 请求/成功/失败累计次数
     */
    TransformTaskDailyStatsSummaryVO selectSummaryTotals();

}
