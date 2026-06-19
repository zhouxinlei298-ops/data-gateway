package org.apollo.data.gateway.domain.service.workflow;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.workflow.WorkflowDefinitionService;
import org.apollo.data.gateway.domain.convert.workflow.WorkflowDefinitionConvert;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowDefinitionDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowDefinitionSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowDefinitionUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowDefinitionVO;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 工作流定义服务实现。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowDefinitionServiceImpl extends AbstractWorkflowCrudService<
        WorkflowDefinition,
        WorkflowDefinitionDTO,
        WorkflowDefinitionSaveDTO,
        WorkflowDefinitionUpdateDTO,
        WorkflowDefinitionVO> implements WorkflowDefinitionService {

    private final WorkflowDefinitionRepository workflowDefinitionRepository;

    @Override
    protected IService<WorkflowDefinition> repository() {
        return workflowDefinitionRepository;
    }

    @Override
    protected WorkflowDefinition convertQuery(WorkflowDefinitionDTO dto) {
        return WorkflowDefinitionConvert.INSTANCE.convertWorkflowDefinition(dto);
    }

    @Override
    protected WorkflowDefinition convertSave(WorkflowDefinitionSaveDTO saveDTO) {
        return WorkflowDefinitionConvert.INSTANCE.convertWorkflowDefinition(saveDTO);
    }

    @Override
    protected WorkflowDefinition convertUpdate(WorkflowDefinitionUpdateDTO updateDTO) {
        return WorkflowDefinitionConvert.INSTANCE.convertWorkflowDefinition(updateDTO);
    }

    @Override
    protected WorkflowDefinitionVO convertVO(WorkflowDefinition entity) {
        return WorkflowDefinitionConvert.INSTANCE.convertWorkflowDefinitionVo(entity);
    }

    @Override
    protected List<WorkflowDefinitionVO> convertVOList(List<WorkflowDefinition> entities) {
        return WorkflowDefinitionConvert.INSTANCE.convertWorkflowDefinitionVoList(entities);
    }

    @Override
    protected Page<WorkflowDefinitionVO> convertVOPage(Page<WorkflowDefinition> page) {
        return WorkflowDefinitionConvert.INSTANCE.convertWorkflowDefinitionVoPage(page);
    }

    @Override
    protected Long updateId(WorkflowDefinitionUpdateDTO updateDTO) {
        return updateDTO.getId();
    }

    @Override
    protected void saveCheck(WorkflowDefinitionSaveDTO saveDTO) {
        ArgumentAssert.notEmpty(saveDTO.getWorkflowKey(), "工作流唯一标识不能为空");
        ArgumentAssert.notEmpty(saveDTO.getWorkflowName(), "工作流名称不能为空");
        ArgumentAssert.notEmpty(saveDTO.getBizType(), "业务类型不能为空");
        if (saveDTO.getVersion() == null) {
            saveDTO.setVersion(1);
        }
        if (saveDTO.getStatus() == null) {
            saveDTO.setStatus(Boolean.TRUE);
        }
    }

    @Override
    protected void updateCheck(WorkflowDefinitionUpdateDTO updateDTO) {
        super.updateCheck(updateDTO);
        ArgumentAssert.notEmpty(updateDTO.getWorkflowKey(), "工作流唯一标识不能为空");
        ArgumentAssert.notEmpty(updateDTO.getWorkflowName(), "工作流名称不能为空");
        ArgumentAssert.notEmpty(updateDTO.getBizType(), "业务类型不能为空");
    }
}
