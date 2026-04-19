package org.apollo.data.gateway.domain.convert;

import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskDailyStats;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskDailyStatsVO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskDailyStatsSaveDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskDailyStatsUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskDailyStatsDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import java.util.List;

/**
 * <p>
 * 数据转换任务每日统计 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-04-19 10:53:57
 */
@Mapper
public interface TransformTaskDailyStatsConvert {

    TransformTaskDailyStatsConvert INSTANCE = Mappers.getMapper(TransformTaskDailyStatsConvert.class);

    /**
     * transformTaskDailyStatsDto转换为TransformTaskDailyStats
     *
     * @param transformTaskDailyStatsDto 数据转换任务每日统计DTO对象
     * @return TransformTaskDailyStats
     */
    TransformTaskDailyStats convertTransformTaskDailyStats(TransformTaskDailyStatsDTO transformTaskDailyStatsDto);

    /**
     * transformTaskDailyStatsSaveDto转换为TransformTaskDailyStats
     *
     * @param transformTaskDailyStatsSaveDto 数据转换任务每日统计保存对象
     * @return TransformTaskDailyStats
     */
    TransformTaskDailyStats convertTransformTaskDailyStats(TransformTaskDailyStatsSaveDTO transformTaskDailyStatsSaveDto);

    /**
     * transformTaskDailyStatsUpdateDto转换为TransformTaskDailyStats
     *
     * @param transformTaskDailyStatsUpdateDto 数据转换任务每日统计更新对象
     * @return TransformTaskDailyStats
     */
    TransformTaskDailyStats convertTransformTaskDailyStats(TransformTaskDailyStatsUpdateDTO transformTaskDailyStatsUpdateDto);

    /**
     * TransformTaskDailyStats转换为TransformTaskDailyStatsVO
     *
     * @param transformTaskDailyStats 数据转换任务每日统计DTO对象
     * @return TransformTaskDailyStatsVO
     */
    TransformTaskDailyStatsVO convertTransformTaskDailyStatsVo(TransformTaskDailyStats transformTaskDailyStats);

    /**
     * transformTaskDailyStats列表转换为TransformTaskDailyStatsVO列表
     *
     * @param transformTaskDailyStatsList 数据转换任务每日统计列表
     * @return List<TransformTaskDailyStatsVO>
     */
    List<TransformTaskDailyStatsVO> convertTransformTaskDailyStatsVoList(List<TransformTaskDailyStats> transformTaskDailyStatsList);

    /**
     * 数据转换任务每日统计分页对象转换为TransformTaskDailyStatsVO分页对象
     *
     * @param transformTaskDailyStatsPage 数据转换任务每日统计分页对象
     * @return Page<TransformTaskDailyStatsVO>
     */
    Page<TransformTaskDailyStatsVO> convertTransformTaskDailyStatsVoPage(Page<TransformTaskDailyStats> transformTaskDailyStatsPage);
}
