package org.apollo.data.gateway.domain.service.workflow;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.application.service.workflow.WorkflowNodeService;
import org.apollo.data.gateway.domain.convert.workflow.WorkflowNodeConvert;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowNodeDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowNodeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowNodeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowNodeVO;
import org.apollo.data.gateway.domain.repository.api.ApiModelRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowNodeRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiModelInfo;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowNode;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeRouteService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 工作流节点服务实现。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowNodeServiceImpl extends AbstractWorkflowCrudService<
        WorkflowNode,
        WorkflowNodeDTO,
        WorkflowNodeSaveDTO,
        WorkflowNodeUpdateDTO,
        WorkflowNodeVO> implements WorkflowNodeService {

    private final WorkflowNodeRepository workflowNodeRepository;
    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final ApiModelRepository apiModelRepository;
    private final WorkflowRuntimeRouteService workflowRuntimeRouteService;

    @Override
    protected IService<WorkflowNode> repository() {
        return workflowNodeRepository;
    }

    @Override
    protected WorkflowNode convertQuery(WorkflowNodeDTO dto) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNode(dto);
    }

    @Override
    protected WorkflowNode convertSave(WorkflowNodeSaveDTO saveDTO) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNode(saveDTO);
    }

    @Override
    protected WorkflowNode convertUpdate(WorkflowNodeUpdateDTO updateDTO) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNode(updateDTO);
    }

    @Override
    protected WorkflowNodeVO convertVO(WorkflowNode entity) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNodeVo(entity);
    }

    @Override
    protected List<WorkflowNodeVO> convertVOList(List<WorkflowNode> entities) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNodeVoList(entities);
    }

    @Override
    protected Page<WorkflowNodeVO> convertVOPage(Page<WorkflowNode> page) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNodeVoPage(page);
    }

    @Override
    public Page<WorkflowNodeVO> page(Page<WorkflowNode> page, WorkflowNodeDTO dto) {
        WorkflowNode entity = convertQuery(dto);
        QueryWrapper<WorkflowNode> wrapper = new QueryWrapper<>(entity);
        wrapper.lambda().orderByAsc(WorkflowNode::getSort);
        return convertVOPage(workflowNodeRepository.page(page, wrapper));
    }

    @Override
    public List<WorkflowNodeVO> list(WorkflowNodeDTO dto) {
        WorkflowNode entity = convertQuery(dto);
        QueryWrapper<WorkflowNode> wrapper = new QueryWrapper<>(entity);
        wrapper.lambda().orderByAsc(WorkflowNode::getSort);
        return convertVOList(workflowNodeRepository.list(wrapper));
    }

    @Override
    protected Long updateId(WorkflowNodeUpdateDTO updateDTO) {
        return updateDTO.getId();
    }

    @Override
    protected Long extractWorkflowId(WorkflowNode entity) {
        return entity == null ? null : entity.getWorkflowId();
    }

    @Override
    protected void saveCheck(WorkflowNodeSaveDTO saveDTO) {
        assertWorkflowNotEnabled(saveDTO.getWorkflowId());
        fillModelNodeInfo(saveDTO);
        assertWorkflowNotEnabled(saveDTO.getWorkflowId());
        checkConfig(saveDTO.getWorkflowId(), saveDTO.getNodeKey(), saveDTO.getNodeName(), saveDTO.getNodeType(), saveDTO.getSourceModelCode());
        if (saveDTO.getRunMode() == null) {
            saveDTO.setRunMode("SYNC");
        }
        if (saveDTO.getFailStrategy() == null) {
            saveDTO.setFailStrategy("CONTINUE");
        }
        if (saveDTO.getSort() == null) {
            saveDTO.setSort(0);
        }
        if (saveDTO.getStatus() == null) {
            saveDTO.setStatus(Boolean.TRUE);
        }
    }

    @Override
    protected void updateCheck(WorkflowNodeUpdateDTO updateDTO) {
        super.updateCheck(updateDTO);
        assertWorkflowNotEnabled(updateDTO.getWorkflowId());
        fillModelNodeInfo(updateDTO);
        checkConfig(updateDTO.getWorkflowId(), updateDTO.getNodeKey(), updateDTO.getNodeName(), updateDTO.getNodeType(), updateDTO.getSourceModelCode());
    }

    @Override
    protected void afterSave(WorkflowNode entity) {
        workflowNodeRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    @Override
    protected void afterUpdate(WorkflowNode entity) {
        workflowNodeRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    @Override
    protected void afterUpdate(WorkflowNode entity, WorkflowNode oldEntity) {
        if (oldEntity != null) {
            workflowNodeRepository.clearListCache(oldEntity.getWorkflowId());
        }
        workflowNodeRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    @Override
    protected void afterDelete(WorkflowNode entity) {
        workflowNodeRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    private void checkConfig(Long workflowId, String nodeKey, String nodeName, String nodeType, String sourceModelCode) {
        ArgumentAssert.notNull(workflowId, "工作流ID不能为空");
        ArgumentAssert.notNull(workflowDefinitionRepository.getById(workflowId), "工作流定义不存在");
        ArgumentAssert.notEmpty(nodeKey, "节点编码不能为空");
        ArgumentAssert.notEmpty(nodeName, "节点名称不能为空");
        ArgumentAssert.notEmpty(nodeType, "节点类型不能为空");
        ArgumentAssert.notEmpty(sourceModelCode, "节点API模型不能为空");
    }

    private void fillModelNodeInfo(WorkflowNodeSaveDTO saveDTO) {
        ArgumentAssert.notEmpty(saveDTO.getSourceModelCode(), "节点API模型不能为空");
        ApiModelInfo apiModel = apiModelRepository.getByCode(null, saveDTO.getSourceModelCode());
        ArgumentAssert.notNull(apiModel, "节点API模型不存在");
        saveDTO.setNodeKey(apiModel.getCode());
        saveDTO.setNodeName(StringUtils.defaultIfBlank(apiModel.getName(), apiModel.getCode()));
        saveDTO.setSourceModelName(apiModel.getName());
    }

    private void fillModelNodeInfo(WorkflowNodeUpdateDTO updateDTO) {
        ArgumentAssert.notEmpty(updateDTO.getSourceModelCode(), "节点API模型不能为空");
        ApiModelInfo apiModel = apiModelRepository.getByCode(null, updateDTO.getSourceModelCode());
        ArgumentAssert.notNull(apiModel, "节点API模型不存在");
        updateDTO.setNodeKey(apiModel.getCode());
        updateDTO.setNodeName(StringUtils.defaultIfBlank(apiModel.getName(), apiModel.getCode()));
        updateDTO.setSourceModelName(apiModel.getName());
    }
}
