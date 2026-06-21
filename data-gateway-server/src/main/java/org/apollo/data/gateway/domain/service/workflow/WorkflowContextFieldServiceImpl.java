package org.apollo.data.gateway.domain.service.workflow;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.workflow.WorkflowContextFieldService;
import org.apollo.data.gateway.domain.convert.workflow.WorkflowContextFieldConvert;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowContextFieldDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowContextFieldSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowContextFieldUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowContextFieldVO;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowContextFieldRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowContextField;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeRouteService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 工作流上下文字段服务实现。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowContextFieldServiceImpl extends AbstractWorkflowCrudService<
        WorkflowContextField,
        WorkflowContextFieldDTO,
        WorkflowContextFieldSaveDTO,
        WorkflowContextFieldUpdateDTO,
        WorkflowContextFieldVO> implements WorkflowContextFieldService {

    private final WorkflowContextFieldRepository workflowContextFieldRepository;
    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final WorkflowRuntimeRouteService workflowRuntimeRouteService;

    @Override
    protected IService<WorkflowContextField> repository() {
        return workflowContextFieldRepository;
    }

    @Override
    protected WorkflowContextField convertQuery(WorkflowContextFieldDTO dto) {
        return WorkflowContextFieldConvert.INSTANCE.convertWorkflowContextField(dto);
    }

    @Override
    protected WorkflowContextField convertSave(WorkflowContextFieldSaveDTO saveDTO) {
        return WorkflowContextFieldConvert.INSTANCE.convertWorkflowContextField(saveDTO);
    }

    @Override
    protected WorkflowContextField convertUpdate(WorkflowContextFieldUpdateDTO updateDTO) {
        return WorkflowContextFieldConvert.INSTANCE.convertWorkflowContextField(updateDTO);
    }

    @Override
    protected WorkflowContextFieldVO convertVO(WorkflowContextField entity) {
        return WorkflowContextFieldConvert.INSTANCE.convertWorkflowContextFieldVo(entity);
    }

    @Override
    protected List<WorkflowContextFieldVO> convertVOList(List<WorkflowContextField> entities) {
        return WorkflowContextFieldConvert.INSTANCE.convertWorkflowContextFieldVoList(entities);
    }

    @Override
    protected Page<WorkflowContextFieldVO> convertVOPage(Page<WorkflowContextField> page) {
        return WorkflowContextFieldConvert.INSTANCE.convertWorkflowContextFieldVoPage(page);
    }

    @Override
    protected Long updateId(WorkflowContextFieldUpdateDTO updateDTO) {
        return updateDTO.getId();
    }

    @Override
    protected Long extractWorkflowId(WorkflowContextField entity) {
        return entity == null ? null : entity.getWorkflowId();
    }

    @Override
    protected void saveCheck(WorkflowContextFieldSaveDTO saveDTO) {
        assertWorkflowNotEnabled(saveDTO.getWorkflowId());
        checkConfig(saveDTO.getWorkflowId(), saveDTO.getFieldKey(), saveDTO.getFieldName(), saveDTO.getSourceExpr());
        if (saveDTO.getExtractSource() == null) {
            saveDTO.setExtractSource("SCHEMA_BODY");
        }
        if (saveDTO.getRequiredFlag() == null) {
            saveDTO.setRequiredFlag(Boolean.FALSE);
        }
        if (saveDTO.getSearchable() == null) {
            saveDTO.setSearchable(Boolean.FALSE);
        }
        if (saveDTO.getSensitiveFlag() == null) {
            saveDTO.setSensitiveFlag(Boolean.FALSE);
        }
        if (saveDTO.getSort() == null) {
            saveDTO.setSort(0);
        }
        if (saveDTO.getStatus() == null) {
            saveDTO.setStatus(Boolean.TRUE);
        }
    }

    @Override
    protected void updateCheck(WorkflowContextFieldUpdateDTO updateDTO) {
        super.updateCheck(updateDTO);
        assertWorkflowNotEnabled(updateDTO.getWorkflowId());
        checkConfig(updateDTO.getWorkflowId(), updateDTO.getFieldKey(), updateDTO.getFieldName(), updateDTO.getSourceExpr());
    }

    @Override
    protected void afterSave(WorkflowContextField entity) {
        workflowContextFieldRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    @Override
    protected void afterUpdate(WorkflowContextField entity) {
        workflowContextFieldRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    @Override
    protected void afterUpdate(WorkflowContextField entity, WorkflowContextField oldEntity) {
        if (oldEntity != null) {
            workflowContextFieldRepository.clearListCache(oldEntity.getWorkflowId());
        }
        workflowContextFieldRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    @Override
    protected void afterDelete(WorkflowContextField entity) {
        workflowContextFieldRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    private void checkConfig(Long workflowId, String fieldKey, String fieldName, String sourceExpr) {
        ArgumentAssert.notNull(workflowId, "工作流ID不能为空");
        ArgumentAssert.notNull(workflowDefinitionRepository.getById(workflowId), "工作流定义不存在");
        ArgumentAssert.notEmpty(fieldKey, "字段编码不能为空");
        ArgumentAssert.notEmpty(fieldName, "字段名称不能为空");
        ArgumentAssert.notEmpty(sourceExpr, "取值表达式不能为空");
    }
}
