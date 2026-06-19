package org.apollo.data.gateway.domain.service.workflow;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.workflow.WorkflowTriggerService;
import org.apollo.data.gateway.domain.convert.workflow.WorkflowTriggerConvert;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowTriggerVO;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowNodeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTriggerRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 工作流触发规则服务实现。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowTriggerServiceImpl extends AbstractWorkflowCrudService<
        WorkflowTrigger,
        WorkflowTriggerDTO,
        WorkflowTriggerSaveDTO,
        WorkflowTriggerUpdateDTO,
        WorkflowTriggerVO> implements WorkflowTriggerService {

    private final WorkflowTriggerRepository workflowTriggerRepository;
    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final WorkflowNodeRepository workflowNodeRepository;

    @Override
    protected IService<WorkflowTrigger> repository() {
        return workflowTriggerRepository;
    }

    @Override
    protected WorkflowTrigger convertQuery(WorkflowTriggerDTO dto) {
        return WorkflowTriggerConvert.INSTANCE.convertWorkflowTrigger(dto);
    }

    @Override
    protected WorkflowTrigger convertSave(WorkflowTriggerSaveDTO saveDTO) {
        return WorkflowTriggerConvert.INSTANCE.convertWorkflowTrigger(saveDTO);
    }

    @Override
    protected WorkflowTrigger convertUpdate(WorkflowTriggerUpdateDTO updateDTO) {
        return WorkflowTriggerConvert.INSTANCE.convertWorkflowTrigger(updateDTO);
    }

    @Override
    protected WorkflowTriggerVO convertVO(WorkflowTrigger entity) {
        return WorkflowTriggerConvert.INSTANCE.convertWorkflowTriggerVo(entity);
    }

    @Override
    protected List<WorkflowTriggerVO> convertVOList(List<WorkflowTrigger> entities) {
        return WorkflowTriggerConvert.INSTANCE.convertWorkflowTriggerVoList(entities);
    }

    @Override
    protected Page<WorkflowTriggerVO> convertVOPage(Page<WorkflowTrigger> page) {
        return WorkflowTriggerConvert.INSTANCE.convertWorkflowTriggerVoPage(page);
    }

    @Override
    protected Long updateId(WorkflowTriggerUpdateDTO updateDTO) {
        return updateDTO.getId();
    }

    @Override
    protected void saveCheck(WorkflowTriggerSaveDTO saveDTO) {
        checkConfig(saveDTO.getWorkflowId(), saveDTO.getTriggerNodeKey(), saveDTO.getTriggerType(),
                saveDTO.getBusinessKeyCode(), saveDTO.getBusinessKeyName(), saveDTO.getBusinessKeyExpr());
        if (saveDTO.getPriority() == null) {
            saveDTO.setPriority(0);
        }
        if (saveDTO.getStatus() == null) {
            saveDTO.setStatus(Boolean.TRUE);
        }
    }

    @Override
    protected void updateCheck(WorkflowTriggerUpdateDTO updateDTO) {
        super.updateCheck(updateDTO);
        checkConfig(updateDTO.getWorkflowId(), updateDTO.getTriggerNodeKey(), updateDTO.getTriggerType(),
                updateDTO.getBusinessKeyCode(), updateDTO.getBusinessKeyName(), updateDTO.getBusinessKeyExpr());
    }

    @Override
    protected void afterSave(WorkflowTrigger entity) {
        workflowTriggerRepository.clearTriggerListCache();
    }

    @Override
    protected void afterUpdate(WorkflowTrigger entity) {
        workflowTriggerRepository.clearTriggerListCache();
    }

    @Override
    protected void afterDelete(WorkflowTrigger entity) {
        workflowTriggerRepository.clearTriggerListCache();
    }

    private void checkConfig(Long workflowId, String triggerNodeKey, String triggerType,
                             String businessKeyCode, String businessKeyName, String businessKeyExpr) {
        ArgumentAssert.notNull(workflowId, "工作流ID不能为空");
        ArgumentAssert.notNull(workflowDefinitionRepository.getById(workflowId), "工作流定义不存在");
        ArgumentAssert.notEmpty(triggerType, "触发类型不能为空");
        ArgumentAssert.notEmpty(triggerNodeKey, "触发节点编码不能为空");
        ArgumentAssert.notNull(workflowNodeRepository.getByWorkflowIdAndNodeKey(workflowId, triggerNodeKey), "触发节点不存在");
        ArgumentAssert.notEmpty(businessKeyCode, "业务标识编码不能为空");
        ArgumentAssert.notEmpty(businessKeyName, "业务标识名称不能为空");
        ArgumentAssert.notEmpty(businessKeyExpr, "业务标识取值表达式不能为空");
    }
}
