package org.apollo.data.gateway.application.service.workflow;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowDefinitionDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowDefinitionSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowDefinitionUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowConfigValidateVO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowDefinitionVO;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;

import java.util.List;

/**
 * 工作流定义服务。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
public interface WorkflowDefinitionService {

    /**
     * 工作流定义分页查询
     *
     * @param page 分页入参
     * @param dto  工作流定义DTO分页查询对象
     * @return Page<WorkflowDefinitionVO>
     */
    Page<WorkflowDefinitionVO> page(Page<WorkflowDefinition> page, WorkflowDefinitionDTO dto);

    /**
     * 工作流定义列表查询
     *
     * @param dto 工作流定义DTO查询对象
     * @return List<WorkflowDefinitionVO>
     */
    List<WorkflowDefinitionVO> list(WorkflowDefinitionDTO dto);

    /**
     * 工作流定义详情查询
     *
     * @param id id
     * @return WorkflowDefinitionVO
     */
    WorkflowDefinitionVO getById(Long id);

    /**
     * 新增工作流定义
     *
     * @param saveDTO 工作流定义新增对象
     * @return boolean
     */
    boolean save(WorkflowDefinitionSaveDTO saveDTO);

    /**
     * 修改工作流定义
     *
     * @param updateDTO 工作流定义修改对象
     * @return boolean
     */
    boolean updateById(WorkflowDefinitionUpdateDTO updateDTO);

    /**
     * 更新工作流定义启用状态。启用时执行配置校验并刷新路由缓存，禁用时清理路由缓存。
     *
     * @param id     工作流定义ID
     * @param status 目标状态
     * @return WorkflowConfigValidateVO 状态更新结果
     */
    WorkflowConfigValidateVO updateStatus(Long id, Boolean status);

    /**
     * 删除工作流定义
     *
     * @param id id
     * @return boolean
     */
    boolean deleteById(Long id);

    /**
     * 工作流配置校验，校验通过后自动启用
     *
     * @param workflowId 工作流ID
     * @return WorkflowConfigValidateVO 校验结果
     */
    WorkflowConfigValidateVO validateConfig(Long workflowId);

    /**
     * 基于已存在的工作流定义创建新版本（草稿状态）。
     * 复制工作流定义、触发规则、节点、连线，version+1，status=false。
     *
     * @param workflowId 源工作流定义ID
     * @return 新版本工作流定义ID
     */
    Long createNewVersion(Long workflowId);
}
