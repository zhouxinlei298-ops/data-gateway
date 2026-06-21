package org.apollo.data.gateway.domain.service.workflow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.application.service.workflow.WorkflowTriggerService;
import org.apollo.data.gateway.domain.convert.workflow.WorkflowTriggerConvert;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowTriggerVO;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowContextFieldRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowNodeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTriggerRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowContextField;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowNode;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeRouteService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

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
public class WorkflowTriggerServiceImpl implements WorkflowTriggerService {

    private static final String NODE_TYPE_START = "START";

    private final WorkflowTriggerRepository workflowTriggerRepository;
    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final WorkflowNodeRepository workflowNodeRepository;
    private final WorkflowContextFieldRepository workflowContextFieldRepository;
    private final WorkflowRuntimeRouteService workflowRuntimeRouteService;

    @Override
    public Page<WorkflowTriggerVO> page(Page<WorkflowTrigger> page, WorkflowTriggerDTO dto) {
        queryPageCheck(dto);
        WorkflowTrigger entity = convertPageQueryModel(dto);
        QueryWrapper<WorkflowTrigger> queryWrapper = new QueryWrapper<>(entity);
        buildPageQueryWrapper(entity, queryWrapper);
        Page<WorkflowTrigger> triggerPage = workflowTriggerRepository.page(page, queryWrapper);
        return assignment(convertTriggerVoPage(triggerPage));
    }

    private void queryPageCheck(WorkflowTriggerDTO dto) {
    }

    private WorkflowTrigger convertPageQueryModel(WorkflowTriggerDTO dto) {
        return WorkflowTriggerConvert.INSTANCE.convertWorkflowTrigger(dto);
    }

    private void buildPageQueryWrapper(WorkflowTrigger entity, QueryWrapper<WorkflowTrigger> queryWrapper) {
    }

    private Page<WorkflowTriggerVO> convertTriggerVoPage(Page<WorkflowTrigger> page) {
        return WorkflowTriggerConvert.INSTANCE.convertWorkflowTriggerVoPage(page);
    }

    private Page<WorkflowTriggerVO> assignment(Page<WorkflowTriggerVO> voPage) {
        return voPage;
    }

    @Override
    public List<WorkflowTriggerVO> list(WorkflowTriggerDTO dto) {
        queryListCheck(dto);
        WorkflowTrigger entity = convertListQueryModel(dto);
        QueryWrapper<WorkflowTrigger> queryWrapper = new QueryWrapper<>(entity);
        buildListQueryWrapper(entity, queryWrapper);
        List<WorkflowTrigger> triggerList = workflowTriggerRepository.list(queryWrapper);
        return assignment(convertTriggerVoList(triggerList));
    }

    private void queryListCheck(WorkflowTriggerDTO dto) {
    }

    private WorkflowTrigger convertListQueryModel(WorkflowTriggerDTO dto) {
        return WorkflowTriggerConvert.INSTANCE.convertWorkflowTrigger(dto);
    }

    private void buildListQueryWrapper(WorkflowTrigger entity, QueryWrapper<WorkflowTrigger> queryWrapper) {
    }

    private List<WorkflowTriggerVO> convertTriggerVoList(List<WorkflowTrigger> list) {
        return WorkflowTriggerConvert.INSTANCE.convertWorkflowTriggerVoList(list);
    }

    private List<WorkflowTriggerVO> assignment(List<WorkflowTriggerVO> voList) {
        return voList;
    }

    @Override
    public WorkflowTriggerVO getById(Long id) {
        WorkflowTrigger entity = workflowTriggerRepository.getById(id);
        return assignment(convertTriggerVo(entity));
    }

    @Override
    public WorkflowTriggerVO getByWorkflowId(Long workflowId) {
        ArgumentAssert.notNull(workflowId, "工作流ID不能为空");
        WorkflowTrigger trigger = workflowTriggerRepository.getOne(new LambdaQueryWrapper<WorkflowTrigger>()
                .eq(WorkflowTrigger::getWorkflowId, workflowId)
                .last("LIMIT 1"));
        return trigger == null ? null : convertTriggerVo(trigger);
    }

    private WorkflowTriggerVO convertTriggerVo(WorkflowTrigger entity) {
        return WorkflowTriggerConvert.INSTANCE.convertWorkflowTriggerVo(entity);
    }

    private WorkflowTriggerVO assignment(WorkflowTriggerVO vo) {
        return vo;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(WorkflowTriggerSaveDTO saveDTO) {
        saveCheck(saveDTO);
        WorkflowTrigger entity = convertSaveModel(saveDTO);
        boolean result = workflowTriggerRepository.save(entity);
        if (result) {
            afterSave(entity);
        }
        return result;
    }

    private void saveCheck(WorkflowTriggerSaveDTO saveDTO) {
        assertWorkflowNotEnabled(saveDTO.getWorkflowId());
        if (saveDTO.getPriority() == null) {
            saveDTO.setPriority(0);
        }
        if (saveDTO.getStatus() == null) {
            saveDTO.setStatus(Boolean.TRUE);
        }
        fillTriggerSourceModel(saveDTO);
        fillBusinessFieldConfig(saveDTO);
        checkConfig(saveDTO.getWorkflowId(), saveDTO.getTriggerNodeKey(), saveDTO.getTriggerType(),
                saveDTO.getBusinessKeyCode(), saveDTO.getBusinessKeyExpr());
        checkSingleTrigger(saveDTO.getWorkflowId(), null);
    }

    private WorkflowTrigger convertSaveModel(WorkflowTriggerSaveDTO saveDTO) {
        return WorkflowTriggerConvert.INSTANCE.convertWorkflowTrigger(saveDTO);
    }

    private void afterSave(WorkflowTrigger entity) {
        workflowTriggerRepository.clearTriggerListCache();
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(WorkflowTriggerUpdateDTO updateDTO) {
        updateCheck(updateDTO);
        WorkflowTrigger oldEntity = workflowTriggerRepository.getById(updateDTO.getId());
        WorkflowTrigger entity = convertUpdateModel(updateDTO);
        LambdaUpdateWrapper<WorkflowTrigger> updateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(entity, updateWrapper);
        boolean result = workflowTriggerRepository.update(entity, updateWrapper);
        if (result) {
            afterUpdate(entity);
        }
        return result;
    }

    private void updateCheck(WorkflowTriggerUpdateDTO updateDTO) {
        ArgumentAssert.notNull(updateDTO.getId(), "id不能为空");
        assertWorkflowNotEnabled(updateDTO.getWorkflowId());
        fillTriggerSourceModel(updateDTO);
        fillBusinessFieldConfig(updateDTO);
        checkConfig(updateDTO.getWorkflowId(), updateDTO.getTriggerNodeKey(), updateDTO.getTriggerType(),
                updateDTO.getBusinessKeyCode(), updateDTO.getBusinessKeyExpr());
        checkSingleTrigger(updateDTO.getWorkflowId(), updateDTO.getId());
    }

    private WorkflowTrigger convertUpdateModel(WorkflowTriggerUpdateDTO updateDTO) {
        return WorkflowTriggerConvert.INSTANCE.convertWorkflowTrigger(updateDTO);
    }

    private void buildUpdateWrapper(WorkflowTrigger entity, LambdaUpdateWrapper<WorkflowTrigger> updateWrapper) {
        updateWrapper.eq(WorkflowTrigger::getId, entity.getId());
    }

    private void afterUpdate(WorkflowTrigger entity) {
        workflowTriggerRepository.clearTriggerListCache();
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        WorkflowTrigger entity = workflowTriggerRepository.getById(id);
        deleteCheck(entity);
        boolean result = workflowTriggerRepository.removeById(id);
        if (result) {
            afterDelete(entity);
        }
        return result;
    }

    private void deleteCheck(WorkflowTrigger entity) {
        ArgumentAssert.notNull(entity, "配置不存在，无法删除");
        assertWorkflowNotEnabled(entity.getWorkflowId());
    }

    private void afterDelete(WorkflowTrigger entity) {
        workflowTriggerRepository.clearTriggerListCache();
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

    private void checkConfig(Long workflowId, String triggerNodeKey, String triggerType,
                             String businessKeyCode, String businessKeyExpr) {
        ArgumentAssert.notNull(workflowId, "工作流ID不能为空");
        ArgumentAssert.notNull(workflowDefinitionRepository.getById(workflowId), "工作流定义不存在");
        ArgumentAssert.notEmpty(triggerType, "触发类型不能为空");
        ArgumentAssert.notEmpty(triggerNodeKey, "触发节点编码不能为空");
        ArgumentAssert.notNull(workflowNodeRepository.getByWorkflowIdAndNodeKey(workflowId, triggerNodeKey), "触发节点不存在");
        ArgumentAssert.notEmpty(businessKeyCode, "业务标识编码不能为空");
        ArgumentAssert.notEmpty(businessKeyExpr, "业务标识取值表达式不能为空");
    }

    private void checkSingleTrigger(Long workflowId, Long currentId) {
        LambdaQueryWrapper<WorkflowTrigger> wrapper = new LambdaQueryWrapper<WorkflowTrigger>()
                .eq(WorkflowTrigger::getWorkflowId, workflowId);
        if (currentId != null) {
            wrapper.ne(WorkflowTrigger::getId, currentId);
        }
        long count = workflowTriggerRepository.count(wrapper);
        ArgumentAssert.isTrue(count == 0, "每个工作流定义只能配置一条触发规则");
    }

    private void fillTriggerSourceModel(WorkflowTriggerSaveDTO saveDTO) {
        WorkflowNode triggerNode = getTriggerNode(saveDTO.getWorkflowId(), saveDTO.getTriggerNodeKey());
        saveDTO.setStartModelCode(triggerNode.getSourceModelCode());
    }

    private void fillTriggerSourceModel(WorkflowTriggerUpdateDTO updateDTO) {
        WorkflowNode triggerNode = getTriggerNode(updateDTO.getWorkflowId(), updateDTO.getTriggerNodeKey());
        updateDTO.setStartModelCode(triggerNode.getSourceModelCode());
    }

    private WorkflowNode getTriggerNode(Long workflowId, String triggerNodeKey) {
        ArgumentAssert.notNull(workflowId, "工作流ID不能为空");
        ArgumentAssert.notEmpty(triggerNodeKey, "触发节点编码不能为空");
        WorkflowNode triggerNode = workflowNodeRepository.getByWorkflowIdAndNodeKey(workflowId, triggerNodeKey);
        ArgumentAssert.notNull(triggerNode, "触发节点不存在");
        ArgumentAssert.isTrue(NODE_TYPE_START.equals(triggerNode.getNodeType()), "触发节点必须是开始节点");
        ArgumentAssert.notEmpty(triggerNode.getSourceModelCode(), "触发节点API模型不能为空");
        return triggerNode;
    }

    private void fillBusinessFieldConfig(WorkflowTriggerSaveDTO saveDTO) {
        WorkflowContextField businessKeyField = getContextField(saveDTO.getWorkflowId(), saveDTO.getBusinessKeyCode(), "业务标识字段不存在");
        ArgumentAssert.notEmpty(businessKeyField.getSourceExpr(), "业务标识字段取值表达式不能为空");
        saveDTO.setBusinessKeyName(resolveBusinessKeyName(businessKeyField, saveDTO.getBusinessKeyCode()));
        saveDTO.setBusinessKeyExpr(businessKeyField.getSourceExpr());
        saveDTO.setBusinessNameExpr(resolveOptionalContextFieldExpr(saveDTO.getWorkflowId(), saveDTO.getBusinessNameExpr()));
    }

    private void fillBusinessFieldConfig(WorkflowTriggerUpdateDTO updateDTO) {
        WorkflowContextField businessKeyField = getContextField(updateDTO.getWorkflowId(), updateDTO.getBusinessKeyCode(), "业务标识字段不存在");
        ArgumentAssert.notEmpty(businessKeyField.getSourceExpr(), "业务标识字段取值表达式不能为空");
        updateDTO.setBusinessKeyName(resolveBusinessKeyName(businessKeyField, updateDTO.getBusinessKeyCode()));
        updateDTO.setBusinessKeyExpr(businessKeyField.getSourceExpr());
        updateDTO.setBusinessNameExpr(resolveOptionalContextFieldExpr(updateDTO.getWorkflowId(), updateDTO.getBusinessNameExpr()));
    }

    private String resolveBusinessKeyName(WorkflowContextField businessKeyField, String businessKeyCode) {
        return StringUtils.defaultIfBlank(
                businessKeyField.getFieldName(),
                StringUtils.defaultIfBlank(businessKeyField.getFieldKey(), businessKeyCode));
    }

    private String resolveOptionalContextFieldExpr(Long workflowId, String fieldKeyOrExpr) {
        if (fieldKeyOrExpr == null || fieldKeyOrExpr.isBlank()) {
            return fieldKeyOrExpr;
        }
        return workflowContextFieldRepository.listByWorkflowId(workflowId).stream()
                .filter(field -> fieldKeyOrExpr.equals(field.getFieldKey()))
                .findFirst()
                .map(WorkflowContextField::getSourceExpr)
                .orElse(fieldKeyOrExpr);
    }

    private WorkflowContextField getContextField(Long workflowId, String fieldKey, String message) {
        ArgumentAssert.notEmpty(fieldKey, "业务标识编码不能为空");
        WorkflowContextField contextField = workflowContextFieldRepository.listByWorkflowId(workflowId).stream()
                .filter(field -> fieldKey.equals(field.getFieldKey()))
                .findFirst()
                .orElse(null);
        ArgumentAssert.notNull(contextField, message);
        return contextField;
    }
}
