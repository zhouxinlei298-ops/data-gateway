package org.apollo.data.gateway.application.service.task;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.task.*;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskInstanceVO;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskInstance;

import java.time.LocalDate;
import java.util.List;

/**
 * <p>
 * 数据转换任务实例 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface TransformTaskInstanceService {


    /**
     * 数据转换任务实例分页条件查询
     *
     * @param page                      分页入参
     * @param transformTaskInstanceDto: 数据转换任务实例DTO分页查询对象
     * @return Page<TransformTaskInstanceVO>
     */
    Page<TransformTaskInstanceVO> page(Page<TransformTaskInstance> page, TransformTaskInstanceDTO transformTaskInstanceDto);


    /**
     * 数据转换任务实例集合条件查询
     *
     * @param transformTaskInstanceDto: 数据转换任务实例DTO查询对象
     * @return List<TransformTaskInstanceVO>
     */
    List<TransformTaskInstanceVO> list(TransformTaskInstanceDTO transformTaskInstanceDto);


    /**
     * 根据id查询数据转换任务实例
     *
     * @param id    id
     * @param month 年月
     * @return TransformTaskInstanceVO
     */
    TransformTaskInstanceVO getById(Long id, LocalDate month);

    /**
     * 新增数据转换任务实例
     *
     * @param transformTaskInstanceSaveDto 数据转换任务实例新增DTO
     * @return boolean
     */
    boolean save(TransformTaskInstanceSaveDTO transformTaskInstanceSaveDto);


    /**
     * 修改数据转换任务实例
     *
     * @param transformTaskInstanceUpdateDto 数据转换任务实例修改DTO
     * @return boolean
     */
    boolean updateById(TransformTaskInstanceUpdateDTO transformTaskInstanceUpdateDto);

    /**
     * 根据id删除数据转换任务实例
     *
     * @param id    id
     * @param month 年月
     * @return boolean
     */
    boolean deleteById(Long id, LocalDate month);

    /**
     * 清理数据转换任务实例
     *
     * @param clearTaskInstanceDto 清理任务实例DTO对象
     * @return boolean
     */
    boolean clearTaskInstance(ClearTaskInstanceDTO clearTaskInstanceDto);

}
