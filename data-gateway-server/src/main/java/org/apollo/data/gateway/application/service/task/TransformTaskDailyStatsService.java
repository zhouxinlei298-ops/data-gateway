package org.apollo.data.gateway.application.service.task;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskDailyStatsDTO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskDailyStatsSummaryVO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskDailyStatsVO;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskDailyStats;

import java.time.LocalDate;
import java.util.List;

/**
 * <p>
 * 数据转换任务每日统计 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-04-19 10:53:57
 */
public interface TransformTaskDailyStatsService {


    /**
     * 数据转换任务每日统计分页条件查询
     *
     * @param page                        分页入参
     * @param transformTaskDailyStatsDto: 数据转换任务每日统计DTO分页查询对象
     * @return Page<TransformTaskDailyStatsVO>
     */
    Page<TransformTaskDailyStatsVO> page(Page<TransformTaskDailyStats> page, TransformTaskDailyStatsDTO transformTaskDailyStatsDto);


    /**
     * 数据转换任务每日统计集合条件查询
     *
     * @param transformTaskDailyStatsDto: 数据转换任务每日统计DTO查询对象
     * @return List<TransformTaskDailyStatsVO>
     */
    List<TransformTaskDailyStatsVO> list(TransformTaskDailyStatsDTO transformTaskDailyStatsDto);


    /**
     * 根据id查询数据转换任务每日统计
     *
     * @param id id
     * @return TransformTaskDailyStatsVO
     */
    TransformTaskDailyStatsVO getById(Long id);

    /**
     * 查询存在任务统计数据的日期集合。
     *
     * @return 去重后的统计日期集合
     */
    List<LocalDate> listDistinctStatDates();

    /**
     * 跨租户汇总任务执行累计次数（请求/成功/失败）。
     *
     * @return 累计统计VO
     */
    TransformTaskDailyStatsSummaryVO summaryTotals();

}
