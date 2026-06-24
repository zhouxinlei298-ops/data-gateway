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
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTaskNodeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTriggerRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.*;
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

    private final WorkflowTriggerRepository workflowTriggerRepository;
    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final WorkflowTaskNodeRepository workflowTaskNodeRepository;
    private final WorkflowContextFieldRepository workflowContextFieldRepository;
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
     * 保存检查：编辑锁校验、默认值兜底、回填开始节点模型与业务标识字段、单触发规则约束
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
        fillTriggerSourceModel(saveDTO);
        fillBusinessFieldConfig(saveDTO);
        checkStartNodeRecordKeyConsistency(saveDTO.getWorkflowId(), saveDTO.getTriggerNodeKey(),
                saveDTO.getBusinessKeyCode(), saveDTO.getBusinessKeyExpr());
        checkConfig(saveDTO.getWorkflowId(), saveDTO.getTriggerNodeKey(), saveDTO.getTriggerType(),
                saveDTO.getBusinessKeyCode(), saveDTO.getBusinessKeyExpr());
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
     * 更新检查：编辑锁校验、回填开始节点模型与业务标识字段、单触发规则约束
     *
     * @param updateDTO: 工作流触发规则更新对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void updateCheck(WorkflowTriggerUpdateDTO updateDTO) {
        ArgumentAssert.notNull(updateDTO.getId(), "id不能为空");
        assertWorkflowNotEnabled(updateDTO.getWorkflowId());
        fillTriggerSourceModel(updateDTO);
        fillBusinessFieldConfig(updateDTO);
        checkStartNodeRecordKeyConsistency(updateDTO.getWorkflowId(), updateDTO.getTriggerNodeKey(),
                updateDTO.getBusinessKeyCode(), updateDTO.getBusinessKeyExpr());
        checkConfig(updateDTO.getWorkflowId(), updateDTO.getTriggerNodeKey(), updateDTO.getTriggerType(),
                updateDTO.getBusinessKeyCode(), updateDTO.getBusinessKeyExpr());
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
     * 触发规则配置校验：校验工作流定义存在、触发类型/节点编码/业务标识非空、触发节点存在
     *
     * @param workflowId:       工作流ID
     * @param triggerNodeKey:   触发节点编码
     * @param triggerType:      触发类型
     * @param businessKeyCode:  业务标识编码
     * @param businessKeyExpr:  业务标识取值表达式
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void checkConfig(Long workflowId, String triggerNodeKey, String triggerType,
                             String businessKeyCode, String businessKeyExpr) {
        ArgumentAssert.notNull(workflowId, "工作流ID不能为空");
        ArgumentAssert.notNull(workflowDefinitionRepository.getById(workflowId), "工作流定义不存在");
        ArgumentAssert.notEmpty(triggerType, "触发类型不能为空");
        ArgumentAssert.notEmpty(triggerNodeKey, "触发节点编码不能为空");
        ArgumentAssert.notNull(workflowTaskNodeRepository.getByWorkflowIdAndNodeKey(workflowId, triggerNodeKey), "触发节点不存在");
        ArgumentAssert.notEmpty(businessKeyCode, "业务标识编码不能为空");
        ArgumentAssert.notEmpty(businessKeyExpr, "业务标识取值表达式不能为空");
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

    /**
     * 按触发节点回填保存对象的开始节点模型编码
     *
     * @param saveDTO: 工作流触发规则保存Dto
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void fillTriggerSourceModel(WorkflowTriggerSaveDTO saveDTO) {
        WorkflowTaskNode triggerNode = getTriggerNode(saveDTO.getWorkflowId(), saveDTO.getTriggerNodeKey());
        saveDTO.setStartModelCode(triggerNode.getSourceModelCode());
    }

    /**
     * 按触发节点回填更新对象的开始节点模型编码
     *
     * @param updateDTO: 工作流触发规则更新对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void fillTriggerSourceModel(WorkflowTriggerUpdateDTO updateDTO) {
        WorkflowTaskNode triggerNode = getTriggerNode(updateDTO.getWorkflowId(), updateDTO.getTriggerNodeKey());
        updateDTO.setStartModelCode(triggerNode.getSourceModelCode());
    }

    /**
     * 获取触发节点并校验其为开始节点、已配置API模型
     *
     * @param workflowId:     工作流ID
     * @param triggerNodeKey: 触发节点编码
     * @return WorkflowNode
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowTaskNode getTriggerNode(Long workflowId, String triggerNodeKey) {
        ArgumentAssert.notNull(workflowId, "工作流ID不能为空");
        ArgumentAssert.notEmpty(triggerNodeKey, "触发节点编码不能为空");
        WorkflowTaskNode triggerNode = workflowTaskNodeRepository.getByWorkflowIdAndNodeKey(workflowId, triggerNodeKey);
        ArgumentAssert.notNull(triggerNode, "触发节点不存在");
        ArgumentAssert.isTrue(WorkflowNodeTypeEnum.START.getCode().equals(triggerNode.getNodeType()), "触发节点必须是开始节点");
        ArgumentAssert.notEmpty(triggerNode.getSourceModelCode(), "触发节点API模型不能为空");
        return triggerNode;
    }

    /**
     * 校验触发规则业务标识与开始节点记录标识一致。
     * <p>工作流实例ID由触发业务标识生成；START节点记录是统一节点记录模型的第一条记录。
     * 二者不一致会导致同一次入口请求被拆成不同业务记录，因此在表单提交阶段直接拦截。</p>
     *
     * @param workflowId:      工作流ID
     * @param triggerNodeKey:  触发节点编码
     * @param businessKeyCode: 业务标识编码
     * @param businessKeyExpr: 业务标识取值表达式
     * @author zhouxinlei
     * @since 2026-06-24
     */
    private void checkStartNodeRecordKeyConsistency(Long workflowId,
                                                    String triggerNodeKey,
                                                    String businessKeyCode,
                                                    String businessKeyExpr) {
        WorkflowTaskNode startNode = getTriggerNode(workflowId, triggerNodeKey);
        ArgumentAssert.notEmpty(startNode.getRecordKeyCode(), "开始节点记录标识编码不能为空，请先配置开始节点记录标识");
        ArgumentAssert.notEmpty(startNode.getRecordKeyExpr(), "开始节点记录标识取值表达式不能为空，请先配置开始节点记录标识");
        boolean codeMatched = StringUtils.equals(startNode.getRecordKeyCode(), businessKeyCode);
        boolean exprMatched = StringUtils.equals(startNode.getRecordKeyExpr(), businessKeyExpr);
        ArgumentAssert.isTrue(codeMatched && exprMatched,
                "触发规则业务标识必须与开始节点记录标识一致：开始节点记录标识编码=%s，表达式=%s；触发规则业务标识编码=%s，表达式=%s"
                        .formatted(startNode.getRecordKeyCode(), startNode.getRecordKeyExpr(),
                                businessKeyCode, businessKeyExpr));
    }

    /**
     * 按上下文字段回填保存对象的业务标识名称、取值表达式、名称取值表达式
     *
     * @param saveDTO: 工作流触发规则保存Dto
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void fillBusinessFieldConfig(WorkflowTriggerSaveDTO saveDTO) {
        WorkflowContextField businessKeyField = getContextField(saveDTO.getWorkflowId(), saveDTO.getBusinessKeyCode(), "业务标识字段不存在");
        ArgumentAssert.notEmpty(businessKeyField.getSourceExpr(), "业务标识字段取值表达式不能为空");
        saveDTO.setBusinessKeyName(resolveBusinessKeyName(businessKeyField, saveDTO.getBusinessKeyCode()));
        saveDTO.setBusinessKeyExpr(businessKeyField.getSourceExpr());
        saveDTO.setBusinessNameExpr(resolveOptionalContextFieldExpr(saveDTO.getWorkflowId(), saveDTO.getBusinessNameExpr()));
    }

    /**
     * 按上下文字段回填更新对象的业务标识名称、取值表达式、名称取值表达式
     *
     * @param updateDTO: 工作流触发规则更新对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void fillBusinessFieldConfig(WorkflowTriggerUpdateDTO updateDTO) {
        WorkflowContextField businessKeyField = getContextField(updateDTO.getWorkflowId(), updateDTO.getBusinessKeyCode(), "业务标识字段不存在");
        ArgumentAssert.notEmpty(businessKeyField.getSourceExpr(), "业务标识字段取值表达式不能为空");
        updateDTO.setBusinessKeyName(resolveBusinessKeyName(businessKeyField, updateDTO.getBusinessKeyCode()));
        updateDTO.setBusinessKeyExpr(businessKeyField.getSourceExpr());
        updateDTO.setBusinessNameExpr(resolveOptionalContextFieldExpr(updateDTO.getWorkflowId(), updateDTO.getBusinessNameExpr()));
    }

    /**
     * 解析业务标识名称：优先字段名称，其次字段编码，最后兜底业务标识编码
     *
     * @param businessKeyField: 业务标识字段
     * @param businessKeyCode:  业务标识编码
     * @return 业务标识名称
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private String resolveBusinessKeyName(WorkflowContextField businessKeyField, String businessKeyCode) {
        return StringUtils.defaultIfBlank(
                businessKeyField.getFieldName(),
                StringUtils.defaultIfBlank(businessKeyField.getFieldKey(), businessKeyCode));
    }

    /**
     * 解析业务名称取值表达式：若入参为上下文字段编码则替换为对应取值表达式，否则原样返回
     *
     * @param workflowId:     工作流ID
     * @param fieldKeyOrExpr: 字段编码或取值表达式
     * @return 取值表达式
     * @author zhouxinlei
     * @since 2026-06-19
     */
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

    /**
     * 根据字段编码获取上下文字段，不存在时抛出断言异常
     *
     * @param workflowId: 工作流ID
     * @param fieldKey:   字段编码
     * @param message:    不存在时的异常提示
     * @return WorkflowContextField
     * @author zhouxinlei
     * @since 2026-06-19
     */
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
