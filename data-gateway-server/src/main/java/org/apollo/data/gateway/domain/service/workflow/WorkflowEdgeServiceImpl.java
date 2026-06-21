package org.apollo.data.gateway.domain.service.workflow;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.workflow.WorkflowEdgeService;
import org.apollo.data.gateway.domain.convert.workflow.WorkflowEdgeConvert;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowEdgeVO;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowEdgeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowNodeRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowEdge;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeRouteService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 工作流节点连线服务实现。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowEdgeServiceImpl extends AbstractWorkflowCrudService<
        WorkflowEdge,
        WorkflowEdgeDTO,
        WorkflowEdgeSaveDTO,
        WorkflowEdgeUpdateDTO,
        WorkflowEdgeVO> implements WorkflowEdgeService {

    private final WorkflowEdgeRepository workflowEdgeRepository;
    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final WorkflowNodeRepository workflowNodeRepository;
    private final WorkflowRuntimeRouteService workflowRuntimeRouteService;

    @Override
    protected IService<WorkflowEdge> repository() {
        return workflowEdgeRepository;
    }

    @Override
    protected WorkflowEdge convertQuery(WorkflowEdgeDTO dto) {
        return WorkflowEdgeConvert.INSTANCE.convertWorkflowEdge(dto);
    }

    @Override
    protected WorkflowEdge convertSave(WorkflowEdgeSaveDTO saveDTO) {
        return WorkflowEdgeConvert.INSTANCE.convertWorkflowEdge(saveDTO);
    }

    @Override
    protected WorkflowEdge convertUpdate(WorkflowEdgeUpdateDTO updateDTO) {
        return WorkflowEdgeConvert.INSTANCE.convertWorkflowEdge(updateDTO);
    }

    @Override
    protected WorkflowEdgeVO convertVO(WorkflowEdge entity) {
        return WorkflowEdgeConvert.INSTANCE.convertWorkflowEdgeVo(entity);
    }

    @Override
    protected List<WorkflowEdgeVO> convertVOList(List<WorkflowEdge> entities) {
        return WorkflowEdgeConvert.INSTANCE.convertWorkflowEdgeVoList(entities);
    }

    @Override
    protected Page<WorkflowEdgeVO> convertVOPage(Page<WorkflowEdge> page) {
        return WorkflowEdgeConvert.INSTANCE.convertWorkflowEdgeVoPage(page);
    }

    @Override
    protected Long updateId(WorkflowEdgeUpdateDTO updateDTO) {
        return updateDTO.getId();
    }

    @Override
    protected Long extractWorkflowId(WorkflowEdge entity) {
        return entity == null ? null : entity.getWorkflowId();
    }

    @Override
    protected void saveCheck(WorkflowEdgeSaveDTO saveDTO) {
        assertWorkflowNotEnabled(saveDTO.getWorkflowId());
        checkConfig(saveDTO.getWorkflowId(), saveDTO.getFromNodeKey(), saveDTO.getToNodeKey());
        if (saveDTO.getStatus() == null) {
            saveDTO.setStatus(Boolean.TRUE);
        }
    }

    @Override
    protected void updateCheck(WorkflowEdgeUpdateDTO updateDTO) {
        super.updateCheck(updateDTO);
        assertWorkflowNotEnabled(updateDTO.getWorkflowId());
        checkConfig(updateDTO.getWorkflowId(), updateDTO.getFromNodeKey(), updateDTO.getToNodeKey());
    }

    @Override
    protected void afterSave(WorkflowEdge entity) {
        workflowEdgeRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    @Override
    protected void afterUpdate(WorkflowEdge entity) {
        workflowEdgeRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    @Override
    protected void afterUpdate(WorkflowEdge entity, WorkflowEdge oldEntity) {
        if (oldEntity != null) {
            workflowEdgeRepository.clearListCache(oldEntity.getWorkflowId());
        }
        workflowEdgeRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    @Override
    protected void afterDelete(WorkflowEdge entity) {
        workflowEdgeRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    private void checkConfig(Long workflowId, String fromNodeKey, String toNodeKey) {
        ArgumentAssert.notNull(workflowId, "工作流ID不能为空");
        ArgumentAssert.notNull(workflowDefinitionRepository.getById(workflowId), "工作流定义不存在");
        ArgumentAssert.notEmpty(fromNodeKey, "起始节点编码不能为空");
        ArgumentAssert.notEmpty(toNodeKey, "目标节点编码不能为空");
        ArgumentAssert.isFalse(fromNodeKey.equals(toNodeKey), "起始节点和目标节点不能相同");
        ArgumentAssert.notNull(workflowNodeRepository.getByWorkflowIdAndNodeKey(workflowId, fromNodeKey), "起始节点不存在");
        ArgumentAssert.notNull(workflowNodeRepository.getByWorkflowIdAndNodeKey(workflowId, toNodeKey), "目标节点不存在");
    }
}
