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
import org.apollo.data.gateway.domain.repository.api.ApiModelDataRepository;
import org.apollo.data.gateway.domain.repository.api.ApiModelRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTaskNodeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTriggerRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiModelData;
import org.apollo.data.gateway.infrastructure.entity.api.ApiModelInfo;
import org.apollo.data.gateway.infrastructure.entity.workflow.*;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeCompletionPolicyEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeRepeatPolicyEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeTriggerModeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeTypeEnum;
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

    private static final String DEFAULT_START_NODE_KEY = "start";
    private static final String REQUEST_DATA_TYPE = "request";

    private final WorkflowTriggerRepository workflowTriggerRepository;
    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final WorkflowTaskNodeRepository workflowTaskNodeRepository;
    private final ApiModelRepository apiModelRepository;
    private final ApiModelDataRepository apiModelDataRepository;
    private final WorkflowRuntimeRouteService workflowRuntimeRouteService;

    /**
     * 工作流触发规则分页查询
     *
     * @param page: 分页入参
     * @param dto:  工作流触发规则DTO分页查询对象
     * @return Page<WorkflowTriggerVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public Page<WorkflowTriggerVO> page(Page<WorkflowTrigger> page, WorkflowTriggerDTO dto) {
        queryPageCheck(dto);
        WorkflowTrigger entity = convertPageQueryModel(dto);
        QueryWrapper<WorkflowTrigger> queryWrapper = new QueryWrapper<>(entity);
        buildPageQueryWrapper(entity, queryWrapper);
        Page<WorkflowTrigger> triggerPage = workflowTriggerRepository.page(page, queryWrapper);
        return assignment(convertTriggerVoPage(triggerPage));
    }

    /**
     * 分页条件检查
     *
     * @param dto: 工作流触发规则DTO对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void queryPageCheck(WorkflowTriggerDTO dto) {
    }

    /**
     * 分页查询模型转换
     *
     * @param dto: 工作流触发规则DTO对象
     * @return WorkflowTrigger
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowTrigger convertPageQueryModel(WorkflowTriggerDTO dto) {
        return WorkflowTriggerConvert.INSTANCE.convertWorkflowTrigger(dto);
    }

    /**
     * 构建分页查询条件
     *
     * @param entity:       工作流触发规则
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void buildPageQueryWrapper(WorkflowTrigger entity, QueryWrapper<WorkflowTrigger> queryWrapper) {
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<WorkflowTriggerVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private Page<WorkflowTriggerVO> convertTriggerVoPage(Page<WorkflowTrigger> page) {
        return WorkflowTriggerConvert.INSTANCE.convertWorkflowTriggerVoPage(page);
    }

    /**
     * 分页,增强返回参数追加
     *
     * @param voPage: 分页显示VO
     * @return Page<WorkflowTriggerVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private Page<WorkflowTriggerVO> assignment(Page<WorkflowTriggerVO> voPage) {
        return voPage;
    }

    /**
     * 工作流触发规则列表查询
     *
     * @param dto: 工作流触发规则DTO查询对象
     * @return List<WorkflowTriggerVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public List<WorkflowTriggerVO> list(WorkflowTriggerDTO dto) {
        queryListCheck(dto);
        WorkflowTrigger entity = convertListQueryModel(dto);
        QueryWrapper<WorkflowTrigger> queryWrapper = new QueryWrapper<>(entity);
        buildListQueryWrapper(entity, queryWrapper);
        List<WorkflowTrigger> triggerList = workflowTriggerRepository.list(queryWrapper);
        return assignment(convertTriggerVoList(triggerList));
    }

    /**
     * 集合条件检查
     *
     * @param dto: 工作流触发规则DTO对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void queryListCheck(WorkflowTriggerDTO dto) {
    }

    /**
     * 列表查询模型转换
     *
     * @param dto: 工作流触发规则DTO对象
     * @return WorkflowTrigger
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowTrigger convertListQueryModel(WorkflowTriggerDTO dto) {
        return WorkflowTriggerConvert.INSTANCE.convertWorkflowTrigger(dto);
    }

    /**
     * 构建列表查询条件
     *
     * @param entity:       工作流触发规则
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void buildListQueryWrapper(WorkflowTrigger entity, QueryWrapper<WorkflowTrigger> queryWrapper) {
    }

    /**
     * 列表显示模型转换
     *
     * @param list: 工作流触发规则列表
     * @return List<WorkflowTriggerVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private List<WorkflowTriggerVO> convertTriggerVoList(List<WorkflowTrigger> list) {
        return WorkflowTriggerConvert.INSTANCE.convertWorkflowTriggerVoList(list);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param voList: 工作流触发规则VO列表
     * @return List<WorkflowTriggerVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private List<WorkflowTriggerVO> assignment(List<WorkflowTriggerVO> voList) {
        return voList;
    }

    /**
     * 工作流触发规则详情查询
     *
     * @param id: id
     * @return WorkflowTriggerVO
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public WorkflowTriggerVO getById(Long id) {
        WorkflowTrigger entity = workflowTriggerRepository.getById(id);
        return assignment(convertTriggerVo(entity));
    }

    /**
     * 根据工作流ID查询触发规则
     *
     * @param workflowId: 工作流ID
     * @return WorkflowTriggerVO
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public WorkflowTriggerVO getByWorkflowId(Long workflowId) {
        ArgumentAssert.notNull(workflowId, "工作流ID不能为空");
        WorkflowTrigger trigger = workflowTriggerRepository.getOne(new LambdaQueryWrapper<WorkflowTrigger>()
                .eq(WorkflowTrigger::getWorkflowId, workflowId)
                .last("LIMIT 1"));
        return trigger == null ? null : convertTriggerVo(trigger);
    }

    /**
     * 详情显示模型转换
     *
     * @param entity: 工作流触发规则
     * @return WorkflowTriggerVO
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowTriggerVO convertTriggerVo(WorkflowTrigger entity) {
        return WorkflowTriggerConvert.INSTANCE.convertWorkflowTriggerVo(entity);
    }

    /**
     * 单条,增强返回参数追加
     *
     * @param vo: 工作流触发规则VO
     * @return WorkflowTriggerVO
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowTriggerVO assignment(WorkflowTriggerVO vo) {
        return vo;
    }

    /**
     * 新增工作流触发规则
     *
     * @param saveDTO 工作流触发规则新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2026-06-19
     */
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

    /**
     * 保存检查：编辑锁校验、默认值兜底、校验入口模型与业务标识、单触发规则约束
     *
     * @param saveDTO: 工作流触发规则保存Dto
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void saveCheck(WorkflowTriggerSaveDTO saveDTO) {
        assertWorkflowNotEnabled(saveDTO.getWorkflowId());
        if (saveDTO.getPriority() == null) {
            saveDTO.setPriority(0);
        }
        if (saveDTO.getStatus() == null) {
            saveDTO.setStatus(Boolean.TRUE);
        }
        fillDefaultStartNodeKey(saveDTO);
        checkConfig(saveDTO.getWorkflowId(), saveDTO.getTriggerNodeKey(), saveDTO.getTriggerType(),
                saveDTO.getStartModelCode(), saveDTO.getBusinessKeyCode());
        normalizeModelFieldConfig(saveDTO);
        checkSingleTrigger(saveDTO.getWorkflowId(), null);
    }

    /**
     * 新增模型转换
     *
     * @param saveDTO: 工作流触发规则保存Dto
     * @return WorkflowTrigger
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowTrigger convertSaveModel(WorkflowTriggerSaveDTO saveDTO) {
        return WorkflowTriggerConvert.INSTANCE.convertWorkflowTrigger(saveDTO);
    }

    /**
     * 新增后处理：失效触发规则列表缓存及工作流路由缓存
     *
     * @param entity: 工作流触发规则
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void afterSave(WorkflowTrigger entity) {
        syncStartNode(entity);
        workflowTriggerRepository.clearTriggerListCache();
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    /**
     * 修改工作流触发规则
     *
     * @param updateDTO 工作流触发规则修改对象
     * @return boolean
     * @author zhouxinlei
     * @since 2026-06-19
     */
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

    /**
     * 更新检查：编辑锁校验、校验入口模型与业务标识、单触发规则约束
     *
     * @param updateDTO: 工作流触发规则更新对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void updateCheck(WorkflowTriggerUpdateDTO updateDTO) {
        ArgumentAssert.notNull(updateDTO.getId(), "id不能为空");
        assertWorkflowNotEnabled(updateDTO.getWorkflowId());
        fillDefaultStartNodeKey(updateDTO);
        checkConfig(updateDTO.getWorkflowId(), updateDTO.getTriggerNodeKey(), updateDTO.getTriggerType(),
                updateDTO.getStartModelCode(), updateDTO.getBusinessKeyCode());
        normalizeModelFieldConfig(updateDTO);
        checkSingleTrigger(updateDTO.getWorkflowId(), updateDTO.getId());
    }

    /**
     * 修改模型转换
     *
     * @param updateDTO: 工作流触发规则更新对象
     * @return WorkflowTrigger
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowTrigger convertUpdateModel(WorkflowTriggerUpdateDTO updateDTO) {
        return WorkflowTriggerConvert.INSTANCE.convertWorkflowTrigger(updateDTO);
    }

    /**
     * 构建修改条件
     *
     * @param entity:        工作流触发规则
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void buildUpdateWrapper(WorkflowTrigger entity, LambdaUpdateWrapper<WorkflowTrigger> updateWrapper) {
        updateWrapper.eq(WorkflowTrigger::getId, entity.getId());
    }

    /**
     * 修改后处理：失效触发规则列表缓存及工作流路由缓存
     *
     * @param entity: 工作流触发规则
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void afterUpdate(WorkflowTrigger entity) {
        syncStartNode(entity);
        workflowTriggerRepository.clearTriggerListCache();
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    /**
     * 删除
     *
     * @param id: id
     * @return boolean
     * @author zhouxinlei
     * @since 2026-06-19
     */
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

    /**
     * 删除检查
     *
     * @param entity: 工作流触发规则
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void deleteCheck(WorkflowTrigger entity) {
        ArgumentAssert.notNull(entity, "配置不存在，无法删除");
        assertWorkflowNotEnabled(entity.getWorkflowId());
    }

    /**
     * 删除后处理：失效触发规则列表缓存及工作流路由缓存
     *
     * @param entity: 工作流触发规则
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void afterDelete(WorkflowTrigger entity) {
        workflowTriggerRepository.clearTriggerListCache();
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    /**
    * 断言工作流定义允许编辑（未启用状态）。
     * 已启用的工作流定义配置锁定，不允许增删改子配置
     *
     * @param workflowId: 工作流ID
     * @author zhouxinlei
     * @since 2026-06-19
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

    /**
     * 触发规则配置校验：校验工作流定义存在、触发类型/节点编码/入口模型/业务标识非空
     *
     * @param workflowId:       工作流ID
     * @param triggerNodeKey:   触发节点编码
     * @param triggerType:      触发类型
     * @param startModelCode:   开始节点模型编码
     * @param businessKeyCode:  业务标识编码
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void checkConfig(Long workflowId, String triggerNodeKey, String triggerType,
                             String startModelCode, String businessKeyCode) {
        ArgumentAssert.notNull(workflowId, "工作流ID不能为空");
        ArgumentAssert.notNull(workflowDefinitionRepository.getById(workflowId), "工作流定义不存在");
        ArgumentAssert.notEmpty(triggerType, "触发类型不能为空");
        ArgumentAssert.notEmpty(triggerNodeKey, "触发节点编码不能为空");
        ArgumentAssert.notEmpty(startModelCode, "开始节点模型编码不能为空");
        ArgumentAssert.notEmpty(businessKeyCode, "业务标识编码不能为空");
    }

    private void normalizeModelFieldConfig(WorkflowTriggerSaveDTO saveDTO) {
        normalizeModelFieldConfig(
                saveDTO.getStartModelCode(),
                saveDTO.getBusinessKeyCode(),
                saveDTO.getBusinessObjectNameCode(),
                (businessKeyField, businessObjectNameField) -> {
                    fillBusinessKey(saveDTO, businessKeyField);
                    fillBusinessObjectName(saveDTO, businessObjectNameField);
                }
        );
    }

    private void normalizeModelFieldConfig(WorkflowTriggerUpdateDTO updateDTO) {
        normalizeModelFieldConfig(
                updateDTO.getStartModelCode(),
                updateDTO.getBusinessKeyCode(),
                updateDTO.getBusinessObjectNameCode(),
                (businessKeyField, businessObjectNameField) -> {
                    fillBusinessKey(updateDTO, businessKeyField);
                    fillBusinessObjectName(updateDTO, businessObjectNameField);
                }
        );
    }

    private void normalizeModelFieldConfig(String startModelCode, String businessKeyCode, String businessObjectNameCode,
                                           ModelFieldConsumer consumer) {
        ApiModelInfo startModel = apiModelRepository.getOne(new QueryWrapper<ApiModelInfo>()
                .select("id")
                .eq("code", startModelCode)
                .eq("status", Boolean.TRUE)
                .last("limit 1"));
        ArgumentAssert.notNull(startModel, "开始节点API模型不存在或未启用");

        ApiModelData businessKeyField = getStartRequestField(startModel.getId(), businessKeyCode);
        ArgumentAssert.notNull(businessKeyField, "业务标识必须选择开始节点API模型的请求字段");

        ApiModelData businessObjectNameField = null;
        if (StringUtils.isNotBlank(businessObjectNameCode)) {
            businessObjectNameField = getStartRequestField(startModel.getId(), businessObjectNameCode);
            ArgumentAssert.notNull(businessObjectNameField, "业务对象名称必须选择开始节点API模型的请求字段");
        }
        consumer.accept(businessKeyField, businessObjectNameField);
    }

    private ApiModelData getStartRequestField(Long modelId, String fieldCode) {
        return apiModelDataRepository.getOne(new QueryWrapper<ApiModelData>()
                .eq("model_id", modelId)
                .eq("data_type", REQUEST_DATA_TYPE)
                .eq("field_code", fieldCode)
                .eq("status", Boolean.TRUE)
                .last("limit 1"));
    }

    private void fillBusinessKey(WorkflowTriggerSaveDTO saveDTO, ApiModelData businessKeyField) {
        saveDTO.setBusinessKeyName(resolveFieldName(businessKeyField));
        saveDTO.setBusinessKeyExpr(resolveFieldExpr(businessKeyField));
    }

    private void fillBusinessKey(WorkflowTriggerUpdateDTO updateDTO, ApiModelData businessKeyField) {
        updateDTO.setBusinessKeyName(resolveFieldName(businessKeyField));
        updateDTO.setBusinessKeyExpr(resolveFieldExpr(businessKeyField));
    }

    private void fillBusinessObjectName(WorkflowTriggerSaveDTO saveDTO, ApiModelData businessObjectNameField) {
        if (businessObjectNameField == null) {
            saveDTO.setBusinessObjectNameCode(null);
            saveDTO.setBusinessObjectName(null);
            saveDTO.setBusinessObjectNameExpr(null);
            return;
        }
        saveDTO.setBusinessObjectName(resolveFieldName(businessObjectNameField));
        saveDTO.setBusinessObjectNameExpr(resolveFieldExpr(businessObjectNameField));
    }

    private void fillBusinessObjectName(WorkflowTriggerUpdateDTO updateDTO, ApiModelData businessObjectNameField) {
        if (businessObjectNameField == null) {
            updateDTO.setBusinessObjectNameCode(null);
            updateDTO.setBusinessObjectName(null);
            updateDTO.setBusinessObjectNameExpr(null);
            return;
        }
        updateDTO.setBusinessObjectName(resolveFieldName(businessObjectNameField));
        updateDTO.setBusinessObjectNameExpr(resolveFieldExpr(businessObjectNameField));
    }

    private String resolveFieldName(ApiModelData modelData) {
        return StringUtils.defaultIfBlank(modelData.getFieldName(), modelData.getFieldCode());
    }

    private String resolveFieldExpr(ApiModelData modelData) {
        return StringUtils.defaultIfBlank(modelData.getFieldPath(), modelData.getFieldCode());
    }

    @FunctionalInterface
    private interface ModelFieldConsumer {
        void accept(ApiModelData businessKeyField, ApiModelData businessObjectNameField);
    }

    /**
     * 校验每个工作流定义只能配置一条触发规则，更新时排除自身
     *
     * @param workflowId: 工作流ID
     * @param currentId:  当前触发规则ID（更新时传入，新增时为null）
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void checkSingleTrigger(Long workflowId, Long currentId) {
        LambdaQueryWrapper<WorkflowTrigger> wrapper = new LambdaQueryWrapper<WorkflowTrigger>()
                .eq(WorkflowTrigger::getWorkflowId, workflowId);
        if (currentId != null) {
            wrapper.ne(WorkflowTrigger::getId, currentId);
        }
        long count = workflowTriggerRepository.count(wrapper);
        ArgumentAssert.isTrue(count == 0, "每个工作流定义只能配置一条触发规则");
    }

    private void fillDefaultStartNodeKey(WorkflowTriggerSaveDTO saveDTO) {
        if (StringUtils.isBlank(saveDTO.getTriggerNodeKey())) {
            saveDTO.setTriggerNodeKey(DEFAULT_START_NODE_KEY);
        }
    }

    private void fillDefaultStartNodeKey(WorkflowTriggerUpdateDTO updateDTO) {
        if (StringUtils.isBlank(updateDTO.getTriggerNodeKey())) {
            updateDTO.setTriggerNodeKey(DEFAULT_START_NODE_KEY);
        }
    }

    /**
     * START 节点是触发规则在编排图中的投影，由触发规则统一创建和维护。
     */
    private void syncStartNode(WorkflowTrigger trigger) {
        WorkflowTaskNode startNode = workflowTaskNodeRepository.getByWorkflowIdAndNodeKey(
                trigger.getWorkflowId(), trigger.getTriggerNodeKey());
        if (startNode == null) {
            startNode = new WorkflowTaskNode()
                    .setWorkflowId(trigger.getWorkflowId())
                    .setNodeKey(trigger.getTriggerNodeKey())
                    .setNodeName("开始")
                    .setNodeType(WorkflowNodeTypeEnum.START.getCode())
                    .setSourceModelName(trigger.getStartModelCode())
                    .setSort(0);
            fillStartNodeConfig(startNode, trigger);
            workflowTaskNodeRepository.save(startNode);
            return;
        }
        ArgumentAssert.isTrue(WorkflowNodeTypeEnum.START.getCode().equals(startNode.getNodeType()), "触发节点必须是开始节点");
        fillStartNodeConfig(startNode, trigger);
        workflowTaskNodeRepository.updateById(startNode);
    }

    private void fillStartNodeConfig(WorkflowTaskNode startNode, WorkflowTrigger trigger) {
        startNode.setSourceModelCode(trigger.getStartModelCode());
        startNode.setTriggerMode(WorkflowNodeTriggerModeEnum.defaultMode().getCode());
        startNode.setRepeatPolicy(WorkflowNodeRepeatPolicyEnum.defaultPolicy().getCode());
        startNode.setCompletionPolicy(WorkflowNodeCompletionPolicyEnum.defaultPolicy().getCode());
        startNode.setStatus(Boolean.TRUE);
    }
}
