package org.apollo.data.gateway.domain.convert.task;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskSaveDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskExportVO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskVO;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * 数据转换任务表 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface TransformTaskConvert {

    TransformTaskConvert INSTANCE = Mappers.getMapper(TransformTaskConvert.class);

    /**
     * transformTaskDto转换为TransformTask
     *
     * @param transformTaskDto 数据转换任务表DTO对象
     * @return TransformTask
     */
    TransformTask convertTransformTask(TransformTaskDTO transformTaskDto);

    /**
     * transformTaskSaveDto转换为TransformTask
     *
     * @param transformTaskSaveDto 数据转换任务表保存对象
     * @return TransformTask
     */
    TransformTask convertTransformTask(TransformTaskSaveDTO transformTaskSaveDto);

    /**
     * transformTaskUpdateDto转换为TransformTask
     *
     * @param transformTaskUpdateDto 数据转换任务表更新对象
     * @return TransformTask
     */
    TransformTask convertTransformTask(TransformTaskUpdateDTO transformTaskUpdateDto);

    /**
     * TransformTask转换为TransformTaskVO
     *
     * @param transformTask 数据转换任务表DTO对象
     * @return TransformTaskVO
     */
    TransformTaskVO convertTransformTaskVo(TransformTask transformTask);

    /**
     * transformTask列表转换为TransformTaskVO列表
     *
     * @param transformTaskList 数据转换任务表列表
     * @return List<TransformTaskVO>
     */
    List<TransformTaskVO> convertTransformTaskVoList(List<TransformTask> transformTaskList);

    /**
     * 数据转换任务表分页对象转换为TransformTaskVO分页对象
     *
     * @param transformTaskPage 数据转换任务表分页对象
     * @return Page<TransformTaskVO>
     */
    Page<TransformTaskVO> convertTransformTaskVoPage(Page<TransformTask> transformTaskPage);

    TransformTaskExportVO convertTransformTaskExportVo(TransformTask transformTask);
}
