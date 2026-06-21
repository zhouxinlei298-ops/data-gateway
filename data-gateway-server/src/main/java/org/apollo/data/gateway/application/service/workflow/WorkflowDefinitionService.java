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
     * 工作流定义分页查询。
     */
    Page<WorkflowDefinitionVO> page(Page<WorkflowDefinition> page, WorkflowDefinitionDTO dto);

    /**
     * 工作流定义列表查询。
     */
    List<WorkflowDefinitionVO> list(WorkflowDefinitionDTO dto);

    /**
     * 工作流定义详情查询。
     */
    WorkflowDefinitionVO getById(Long id);

    /**
     * 新增工作流定义。
     */
    boolean save(WorkflowDefinitionSaveDTO saveDTO);

    /**
     * 修改工作流定义。
     */
    boolean updateById(WorkflowDefinitionUpdateDTO updateDTO);

    /**
     * 删除工作流定义。
     */
    boolean deleteById(Long id);

    /**
     * 工作流配置校验，校验通过后自动启用。
     */
    WorkflowConfigValidateVO validateConfig(Long workflowId);

    /**
     * 基于已存在的工作流定义创建新版本（草稿状态）。
     * 复制工作流定义、触发规则、节点、上下文字段、连线，version+1，status=false。
     *
     * @param workflowId 源工作流定义ID
     * @return 新版本工作流定义ID
     */
    Long createNewVersion(Long workflowId);
}
