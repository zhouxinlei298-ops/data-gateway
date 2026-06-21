package org.apollo.data.gateway.application.service.task;

import com.baomidou.mybatisplus.extension.service.IService;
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

}
