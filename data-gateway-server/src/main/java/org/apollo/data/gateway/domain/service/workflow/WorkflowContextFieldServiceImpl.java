package org.apollo.data.gateway.domain.service.workflow;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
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
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeRouteService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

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
public class WorkflowContextFieldServiceImpl implements WorkflowContextFieldService {

    private final WorkflowContextFieldRepository workflowContextFieldRepository;
    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final WorkflowRuntimeRouteService workflowRuntimeRouteService;

    @Override
    public Page<WorkflowContextFieldVO> page(Page<WorkflowContextField> page, WorkflowContextFieldDTO dto) {
        queryPageCheck(dto);
        WorkflowContextField entity = convertPageQueryModel(dto);
        QueryWrapper<WorkflowContextField> queryWrapper = new QueryWrapper<>(entity);
        buildPageQueryWrapper(entity, queryWrapper);
        Page<WorkflowContextField> contextFieldPage = workflowContextFieldRepository.page(page, queryWrapper);
        return assignment(convertContextFieldVoPage(contextFieldPage));
    }

    private void queryPageCheck(WorkflowContextFieldDTO dto) {
    }

    private WorkflowContextField convertPageQueryModel(WorkflowContextFieldDTO dto) {
        return WorkflowContextFieldConvert.INSTANCE.convertWorkflowContextField(dto);
    }

    private void buildPageQueryWrapper(WorkflowContextField entity, QueryWrapper<WorkflowContextField> queryWrapper) {
    }

    private Page<WorkflowContextFieldVO> convertContextFieldVoPage(Page<WorkflowContextField> page) {
        return WorkflowContextFieldConvert.INSTANCE.convertWorkflowContextFieldVoPage(page);
    }

    private Page<WorkflowContextFieldVO> assignment(Page<WorkflowContextFieldVO> voPage) {
        return voPage;
    }

    @Override
    public List<WorkflowContextFieldVO> list(WorkflowContextFieldDTO dto) {
        queryListCheck(dto);
        WorkflowContextField entity = convertListQueryModel(dto);
        QueryWrapper<WorkflowContextField> queryWrapper = new QueryWrapper<>(entity);
        buildListQueryWrapper(entity, queryWrapper);
        List<WorkflowContextField> contextFieldList = workflowContextFieldRepository.list(queryWrapper);
        return assignment(convertContextFieldVoList(contextFieldList));
    }

    private void queryListCheck(WorkflowContextFieldDTO dto) {
    }

    private WorkflowContextField convertListQueryModel(WorkflowContextFieldDTO dto) {
        return WorkflowContextFieldConvert.INSTANCE.convertWorkflowContextField(dto);
    }

    private void buildListQueryWrapper(WorkflowContextField entity, QueryWrapper<WorkflowContextField> queryWrapper) {
    }

    private List<WorkflowContextFieldVO> convertContextFieldVoList(List<WorkflowContextField> list) {
        return WorkflowContextFieldConvert.INSTANCE.convertWorkflowContextFieldVoList(list);
    }

    private List<WorkflowContextFieldVO> assignment(List<WorkflowContextFieldVO> voList) {
        return voList;
    }

    @Override
    public WorkflowContextFieldVO getById(Long id) {
        WorkflowContextField entity = workflowContextFieldRepository.getById(id);
        return assignment(convertContextFieldVo(entity));
    }

    private WorkflowContextFieldVO convertContextFieldVo(WorkflowContextField entity) {
        return WorkflowContextFieldConvert.INSTANCE.convertWorkflowContextFieldVo(entity);
    }

    private WorkflowContextFieldVO assignment(WorkflowContextFieldVO vo) {
        return vo;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(WorkflowContextFieldSaveDTO saveDTO) {
        saveCheck(saveDTO);
        WorkflowContextField entity = convertSaveModel(saveDTO);
        boolean result = workflowContextFieldRepository.save(entity);
        if (result) {
            afterSave(entity);
        }
        return result;
    }

    private void saveCheck(WorkflowContextFieldSaveDTO saveDTO) {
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

    private WorkflowContextField convertSaveModel(WorkflowContextFieldSaveDTO saveDTO) {
        return WorkflowContextFieldConvert.INSTANCE.convertWorkflowContextField(saveDTO);
    }

    private void afterSave(WorkflowContextField entity) {
        workflowContextFieldRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(WorkflowContextFieldUpdateDTO updateDTO) {
        updateCheck(updateDTO);
        WorkflowContextField oldEntity = workflowContextFieldRepository.getById(updateDTO.getId());
        WorkflowContextField entity = convertUpdateModel(updateDTO);
        LambdaUpdateWrapper<WorkflowContextField> updateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(entity, updateWrapper);
        boolean result = workflowContextFieldRepository.update(entity, updateWrapper);
        if (result) {
            afterUpdate(entity, oldEntity);
        }
        return result;
    }

    private void updateCheck(WorkflowContextFieldUpdateDTO updateDTO) {
        ArgumentAssert.notNull(updateDTO.getId(), "id不能为空");
        assertWorkflowNotEnabled(updateDTO.getWorkflowId());
        checkConfig(updateDTO.getWorkflowId(), updateDTO.getFieldKey(), updateDTO.getFieldName(), updateDTO.getSourceExpr());
    }

    private WorkflowContextField convertUpdateModel(WorkflowContextFieldUpdateDTO updateDTO) {
        return WorkflowContextFieldConvert.INSTANCE.convertWorkflowContextField(updateDTO);
    }

    private void buildUpdateWrapper(WorkflowContextField entity, LambdaUpdateWrapper<WorkflowContextField> updateWrapper) {
        updateWrapper.eq(WorkflowContextField::getId, entity.getId());
    }

    private void afterUpdate(WorkflowContextField entity, WorkflowContextField oldEntity) {
        if (oldEntity != null) {
            workflowContextFieldRepository.clearListCache(oldEntity.getWorkflowId());
        }
        workflowContextFieldRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        WorkflowContextField entity = workflowContextFieldRepository.getById(id);
        deleteCheck(entity);
        boolean result = workflowContextFieldRepository.removeById(id);
        if (result) {
            afterDelete(entity);
        }
        return result;
    }

    private void deleteCheck(WorkflowContextField entity) {
        ArgumentAssert.notNull(entity, "配置不存在，无法删除");
        assertWorkflowNotEnabled(entity.getWorkflowId());
    }

    private void afterDelete(WorkflowContextField entity) {
        workflowContextFieldRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    /**
     * 断言工作流定义允许编辑（未启用状态）。
     */
    private void assertWorkflowNotEnabled(Long workflowId) {
        if (workflowId == null) {
            return;
        }
        WorkflowDefinition definition = workflowDefinitionRepository.getById(workflowId);
        if (definition != null && Boolean.TRUE.equals(definition.getStatus())) {
            ArgumentAssert.isTrue(false, "工作流已启用，配置已锁定，请创建新版本后修改");
        }
    }

    private void checkConfig(Long workflowId, String fieldKey, String fieldName, String sourceExpr) {
        ArgumentAssert.notNull(workflowId, "工作流ID不能为空");
        ArgumentAssert.notNull(workflowDefinitionRepository.getById(workflowId), "工作流定义不存在");
        ArgumentAssert.notEmpty(fieldKey, "字段编码不能为空");
        ArgumentAssert.notEmpty(fieldName, "字段名称不能为空");
        ArgumentAssert.notEmpty(sourceExpr, "取值表达式不能为空");
    }
}
