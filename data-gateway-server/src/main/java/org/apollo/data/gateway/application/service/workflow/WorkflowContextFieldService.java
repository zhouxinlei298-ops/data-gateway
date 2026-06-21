package org.apollo.data.gateway.application.service.workflow;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowContextFieldDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowContextFieldSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowContextFieldUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowContextFieldVO;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowContextField;

import java.util.List;

/**
 * 工作流上下文字段服务。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
public interface WorkflowContextFieldService {

    /**
     * 工作流上下文字段分页查询
     *
     * @param page 分页入参
     * @param dto  工作流上下文字段DTO分页查询对象
     * @return Page<WorkflowContextFieldVO>
     */
    Page<WorkflowContextFieldVO> page(Page<WorkflowContextField> page, WorkflowContextFieldDTO dto);

    /**
     * 工作流上下文字段列表查询
     *
     * @param dto 工作流上下文字段DTO查询对象
     * @return List<WorkflowContextFieldVO>
     */
    List<WorkflowContextFieldVO> list(WorkflowContextFieldDTO dto);

    /**
     * 工作流上下文字段详情查询
     *
     * @param id id
     * @return WorkflowContextFieldVO
     */
    WorkflowContextFieldVO getById(Long id);

    /**
     * 新增工作流上下文字段
     *
     * @param saveDTO 工作流上下文字段新增对象
     * @return boolean
     */
    boolean save(WorkflowContextFieldSaveDTO saveDTO);

    /**
     * 修改工作流上下文字段
     *
     * @param updateDTO 工作流上下文字段修改对象
     * @return boolean
     */
    boolean updateById(WorkflowContextFieldUpdateDTO updateDTO);

    /**
     * 删除工作流上下文字段
     *
     * @param id id
     * @return boolean
     */
    boolean deleteById(Long id);
}
