package org.apollo.data.gateway.domain.convert.task;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskInstanceDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskInstanceQueryDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskInstanceSaveDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskInstanceUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskInstanceVO;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskInstance;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * 数据转换任务实例 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface TransformTaskInstanceConvert {

    TransformTaskInstanceConvert INSTANCE = Mappers.getMapper(TransformTaskInstanceConvert.class);

    /**
     * instanceQueryDto转换为TransformTaskInstance
     *
     * @param instanceQueryDto 数据转换任务实例查询DTO对象
     * @return TransformTaskInstance
     */
    TransformTaskInstance convertTransformTaskInstance(TransformTaskInstanceQueryDTO instanceQueryDto);

    /**
     * transformTaskInstanceDto转换为TransformTaskInstance
     *
     * @param transformTaskInstanceDto 数据转换任务实例DTO对象
     * @return TransformTaskInstance
     */
    TransformTaskInstance convertTransformTaskInstance(TransformTaskInstanceDTO transformTaskInstanceDto);

    /**
     * transformTaskInstanceSaveDto转换为TransformTaskInstance
     *
     * @param transformTaskInstanceSaveDto 数据转换任务实例保存对象
     * @return TransformTaskInstance
     */
    TransformTaskInstance convertTransformTaskInstance(TransformTaskInstanceSaveDTO transformTaskInstanceSaveDto);

    /**
     * transformTaskInstanceUpdateDto转换为TransformTaskInstance
     *
     * @param transformTaskInstanceUpdateDto 数据转换任务实例更新对象
     * @return TransformTaskInstance
     */
    TransformTaskInstance convertTransformTaskInstance(TransformTaskInstanceUpdateDTO transformTaskInstanceUpdateDto);

    /**
     * TransformTaskInstance转换为TransformTaskInstanceVO
     *
     * @param transformTaskInstance 数据转换任务实例DTO对象
     * @return TransformTaskInstanceVO
     */
    TransformTaskInstanceVO convertTransformTaskInstanceVo(TransformTaskInstance transformTaskInstance);

    /**
     * transformTaskInstance列表转换为TransformTaskInstanceVO列表
     *
     * @param transformTaskInstanceList 数据转换任务实例列表
     * @return List<TransformTaskInstanceVO>
     */
    List<TransformTaskInstanceVO> convertTransformTaskInstanceVoList(List<TransformTaskInstance> transformTaskInstanceList);

    /**
     * 数据转换任务实例分页对象转换为TransformTaskInstanceVO分页对象
     *
     * @param transformTaskInstancePage 数据转换任务实例分页对象
     * @return Page<TransformTaskInstanceVO>
     */
    Page<TransformTaskInstanceVO> convertTransformTaskInstanceVoPage(Page<TransformTaskInstance> transformTaskInstancePage);
}
