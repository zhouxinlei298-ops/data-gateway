package org.apollo.data.gateway.domain.convert.task;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskLogDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskLogSaveDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskLogUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskLogVO;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskLog;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * 任务调用日志 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface TransformTaskLogConvert {

    TransformTaskLogConvert INSTANCE = Mappers.getMapper(TransformTaskLogConvert.class);

    /**
     * transformTaskLogDto转换为TransformTaskLog
     *
     * @param transformTaskLogDto 任务调用日志DTO对象
     * @return TransformTaskLog
     */
    TransformTaskLog convertTransformTaskLog(TransformTaskLogDTO transformTaskLogDto);

    /**
     * transformTaskLogSaveDto转换为TransformTaskLog
     *
     * @param transformTaskLogSaveDto 任务调用日志保存对象
     * @return TransformTaskLog
     */
    TransformTaskLog convertTransformTaskLog(TransformTaskLogSaveDTO transformTaskLogSaveDto);

    /**
     * transformTaskLogUpdateDto转换为TransformTaskLog
     *
     * @param transformTaskLogUpdateDto 任务调用日志更新对象
     * @return TransformTaskLog
     */
    TransformTaskLog convertTransformTaskLog(TransformTaskLogUpdateDTO transformTaskLogUpdateDto);

    /**
     * TransformTaskLog转换为TransformTaskLogVO
     *
     * @param transformTaskLog 任务调用日志DTO对象
     * @return TransformTaskLogVO
     */
    TransformTaskLogVO convertTransformTaskLogVo(TransformTaskLog transformTaskLog);

    /**
     * transformTaskLog列表转换为TransformTaskLogVO列表
     *
     * @param transformTaskLogList 任务调用日志列表
     * @return List<TransformTaskLogVO>
     */
    List<TransformTaskLogVO> convertTransformTaskLogVoList(List<TransformTaskLog> transformTaskLogList);

    /**
     * 任务调用日志分页对象转换为TransformTaskLogVO分页对象
     *
     * @param transformTaskLogPage 任务调用日志分页对象
     * @return Page<TransformTaskLogVO>
     */
    Page<TransformTaskLogVO> convertTransformTaskLogVoPage(Page<TransformTaskLog> transformTaskLogPage);
}
