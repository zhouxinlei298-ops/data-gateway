package org.apollo.data.gateway.domain.service.workflow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.application.service.workflow.WorkflowDefinitionService;
import org.apollo.data.gateway.domain.convert.workflow.WorkflowDefinitionConvert;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowDefinitionDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowDefinitionSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowDefinitionUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowConfigValidateVO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowDefinitionVO;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowContextFieldRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowEdgeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowNodeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTriggerRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowContextField;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowEdge;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowNode;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeRouteService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 工作流定义服务实现。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowDefinitionServiceImpl implements WorkflowDefinitionService {

    private static final String NODE_TYPE_START = "START";
    private static final String NODE_TYPE_TASK = "TASK";
    private static final String NODE_TYPE_END = "END";

    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final WorkflowNodeRepository workflowNodeRepository;
    private final WorkflowContextFieldRepository workflowContextFieldRepository;
    private final WorkflowTriggerRepository workflowTriggerRepository;
    private final WorkflowEdgeRepository workflowEdgeRepository;
    private final WorkflowRuntimeRouteService workflowRuntimeRouteService;

    /**
     * 工作流定义分页查询
     *
     * @param page: 分页入参
     * @param dto:  工作流定义DTO分页查询对象
     * @return Page<WorkflowDefinitionVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public Page<WorkflowDefinitionVO> page(Page<WorkflowDefinition> page, WorkflowDefinitionDTO dto) {
        queryPageCheck(dto);
        WorkflowDefinition entity = convertPageQueryModel(dto);
        QueryWrapper<WorkflowDefinition> queryWrapper = new QueryWrapper<>(entity);
        buildPageQueryWrapper(entity, queryWrapper);
        Page<WorkflowDefinition> definitionPage = workflowDefinitionRepository.page(page, queryWrapper);
        return assignment(convertDefinitionVoPage(definitionPage));
    }

    /**
     * 分页条件检查
     *
     * @param dto: 工作流定义DTO对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void queryPageCheck(WorkflowDefinitionDTO dto) {
    }

    /**
     * 分页查询模型转换
     *
     * @param dto: 工作流定义DTO对象
     * @return WorkflowDefinition
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowDefinition convertPageQueryModel(WorkflowDefinitionDTO dto) {
        return WorkflowDefinitionConvert.INSTANCE.convertWorkflowDefinition(dto);
    }

    /**
     * 构建分页查询条件，默认按更新时间倒序
     *
     * @param entity:       工作流定义
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void buildPageQueryWrapper(WorkflowDefinition entity, QueryWrapper<WorkflowDefinition> queryWrapper) {
        queryWrapper.lambda().orderByDesc(WorkflowDefinition::getUpdatedAt);
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<WorkflowDefinitionVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private Page<WorkflowDefinitionVO> convertDefinitionVoPage(Page<WorkflowDefinition> page) {
        return WorkflowDefinitionConvert.INSTANCE.convertWorkflowDefinitionVoPage(page);
    }

    /**
     * 分页,增强返回参数追加
     *
     * @param voPage: 分页显示VO
     * @return Page<WorkflowDefinitionVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private Page<WorkflowDefinitionVO> assignment(Page<WorkflowDefinitionVO> voPage) {
        return voPage;
    }

    /**
     * 工作流定义列表查询
     *
     * @param dto: 工作流定义DTO查询对象
     * @return List<WorkflowDefinitionVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public List<WorkflowDefinitionVO> list(WorkflowDefinitionDTO dto) {
        queryListCheck(dto);
        WorkflowDefinition entity = convertListQueryModel(dto);
        QueryWrapper<WorkflowDefinition> queryWrapper = new QueryWrapper<>(entity);
        buildListQueryWrapper(entity, queryWrapper);
        List<WorkflowDefinition> definitionList = workflowDefinitionRepository.list(queryWrapper);
        return assignment(convertDefinitionVoList(definitionList));
    }

    /**
     * 集合条件检查
     *
     * @param dto: 工作流定义DTO对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void queryListCheck(WorkflowDefinitionDTO dto) {
    }

    /**
     * 列表查询模型转换
     *
     * @param dto: 工作流定义DTO对象
     * @return WorkflowDefinition
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowDefinition convertListQueryModel(WorkflowDefinitionDTO dto) {
        return WorkflowDefinitionConvert.INSTANCE.convertWorkflowDefinition(dto);
    }

    /**
     * 构建列表查询条件，默认按更新时间倒序
     *
     * @param entity:       工作流定义
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void buildListQueryWrapper(WorkflowDefinition entity, QueryWrapper<WorkflowDefinition> queryWrapper) {
        queryWrapper.lambda().orderByDesc(WorkflowDefinition::getUpdatedAt);
    }

    /**
     * 列表显示模型转换
     *
     * @param list: 工作流定义列表
     * @return List<WorkflowDefinitionVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private List<WorkflowDefinitionVO> convertDefinitionVoList(List<WorkflowDefinition> list) {
        return WorkflowDefinitionConvert.INSTANCE.convertWorkflowDefinitionVoList(list);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param voList: 工作流定义VO列表
     * @return List<WorkflowDefinitionVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private List<WorkflowDefinitionVO> assignment(List<WorkflowDefinitionVO> voList) {
        return voList;
    }

    /**
     * 工作流定义详情查询
     *
     * @param id: id
     * @return WorkflowDefinitionVO
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public WorkflowDefinitionVO getById(Long id) {
        WorkflowDefinition entity = workflowDefinitionRepository.getById(id);
        return assignment(convertDefinitionVo(entity));
    }

    /**
     * 详情显示模型转换
     *
     * @param entity: 工作流定义
     * @return WorkflowDefinitionVO
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowDefinitionVO convertDefinitionVo(WorkflowDefinition entity) {
        return WorkflowDefinitionConvert.INSTANCE.convertWorkflowDefinitionVo(entity);
    }

    /**
     * 单条,增强返回参数追加
     *
     * @param vo: 工作流定义VO
     * @return WorkflowDefinitionVO
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowDefinitionVO assignment(WorkflowDefinitionVO vo) {
        return vo;
    }

    /**
     * 新增工作流定义
     *
     * @param saveDTO 工作流定义新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(WorkflowDefinitionSaveDTO saveDTO) {
        saveCheck(saveDTO);
        WorkflowDefinition entity = convertSaveModel(saveDTO);
        boolean result = workflowDefinitionRepository.save(entity);
        if (result) {
            afterSave(entity);
        }
        return result;
    }

    /**
     * 保存检查：基础字段校验、禁止手动启用、版本号/编排/状态默认值兜底
     *
     * @param saveDTO: 工作流定义保存Dto
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void saveCheck(WorkflowDefinitionSaveDTO saveDTO) {
        ArgumentAssert.notEmpty(saveDTO.getWorkflowKey(), "工作流唯一标识不能为空");
        ArgumentAssert.notEmpty(saveDTO.getWorkflowName(), "工作流名称不能为空");
        ArgumentAssert.notEmpty(saveDTO.getBizType(), "业务类型不能为空");
        ArgumentAssert.isFalse(Boolean.TRUE.equals(saveDTO.getStatus()), "工作流定义不能手动启用，请完成配置校验后自动启用");
        if (saveDTO.getVersion() == null) {
            saveDTO.setVersion(1);
        }
        if (saveDTO.getOrchestrationEnabled() == null) {
            saveDTO.setOrchestrationEnabled(Boolean.FALSE);
        }
        if (saveDTO.getStatus() == null) {
            saveDTO.setStatus(Boolean.FALSE);
        }
    }

    /**
     * 新增模型转换
     *
     * @param saveDTO: 工作流定义保存Dto
     * @return WorkflowDefinition
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowDefinition convertSaveModel(WorkflowDefinitionSaveDTO saveDTO) {
        return WorkflowDefinitionConvert.INSTANCE.convertWorkflowDefinition(saveDTO);
    }

    /**
     * 新增后处理：失效工作流路由缓存
     *
     * @param entity: 工作流定义
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void afterSave(WorkflowDefinition entity) {
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    /**
     * 修改工作流定义
     *
     * @param updateDTO 工作流定义修改对象
     * @return boolean
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(WorkflowDefinitionUpdateDTO updateDTO) {
        updateCheck(updateDTO);
        WorkflowDefinition oldEntity = workflowDefinitionRepository.getById(updateDTO.getId());
        WorkflowDefinition entity = convertUpdateModel(updateDTO);
        LambdaUpdateWrapper<WorkflowDefinition> updateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(entity, updateWrapper);
        boolean result = workflowDefinitionRepository.update(entity, updateWrapper);
        if (result) {
            afterUpdate(entity);
        }
        return result;
    }

    /**
     * 更新检查：基础字段校验、已启用定义禁止修改、禁止手动启用
     *
     * @param updateDTO: 工作流定义更新对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void updateCheck(WorkflowDefinitionUpdateDTO updateDTO) {
        ArgumentAssert.notNull(updateDTO.getId(), "id不能为空");
        ArgumentAssert.notEmpty(updateDTO.getWorkflowKey(), "工作流唯一标识不能为空");
        ArgumentAssert.notEmpty(updateDTO.getWorkflowName(), "工作流名称不能为空");
        ArgumentAssert.notEmpty(updateDTO.getBizType(), "业务类型不能为空");
        WorkflowDefinition oldEntity = workflowDefinitionRepository.getById(updateDTO.getId());
        if (oldEntity != null && Boolean.TRUE.equals(oldEntity.getStatus())) {
            ArgumentAssert.isTrue(false, "工作流已启用，配置已锁定，请创建新版本后修改");
        }
        boolean manualEnable = !Boolean.TRUE.equals(oldEntity == null ? null : oldEntity.getStatus())
                && Boolean.TRUE.equals(updateDTO.getStatus());
        ArgumentAssert.isFalse(manualEnable, "工作流定义不能手动启用，请完成配置校验后自动启用");
    }

    /**
     * 修改模型转换
     *
     * @param updateDTO: 工作流定义更新对象
     * @return WorkflowDefinition
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowDefinition convertUpdateModel(WorkflowDefinitionUpdateDTO updateDTO) {
        return WorkflowDefinitionConvert.INSTANCE.convertWorkflowDefinition(updateDTO);
    }

    /**
     * 构建修改条件
     *
     * @param entity:        工作流定义
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void buildUpdateWrapper(WorkflowDefinition entity, LambdaUpdateWrapper<WorkflowDefinition> updateWrapper) {
        updateWrapper.eq(WorkflowDefinition::getId, entity.getId());
    }

    /**
     * 修改后处理：失效工作流路由缓存
     *
     * @param entity: 工作流定义
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void afterUpdate(WorkflowDefinition entity) {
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
        WorkflowDefinition entity = workflowDefinitionRepository.getById(id);
        deleteCheck(entity);
        boolean result = workflowDefinitionRepository.removeById(id);
        if (result) {
            afterDelete(entity);
        }
        return result;
    }

    /**
     * 删除检查：定义必须存在且未启用
     *
     * @param entity: 工作流定义
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void deleteCheck(WorkflowDefinition entity) {
        ArgumentAssert.notNull(entity, "工作流定义不存在");
        if (Boolean.TRUE.equals(entity.getStatus())) {
            ArgumentAssert.isTrue(false, "工作流已启用，不能删除已启用的工作流定义，请先创建新版本或禁用后删除");
        }
    }

    /**
     * 删除后处理：失效工作流路由缓存
     *
     * @param entity: 工作流定义
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void afterDelete(WorkflowDefinition entity) {
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    /**
     * 基于已存在的工作流定义创建新版本（草稿状态），复制触发规则、节点、上下文字段、连线，version+1
     *
     * @param workflowId: 源工作流定义ID
     * @return 新版本工作流定义ID
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public Long createNewVersion(Long workflowId) {
        ArgumentAssert.notNull(workflowId, "工作流ID不能为空");
        WorkflowDefinition source = workflowDefinitionRepository.getById(workflowId);
        ArgumentAssert.notNull(source, "源工作流定义不存在");
        ArgumentAssert.isTrue(Boolean.TRUE.equals(source.getStatus()),
                "只能基于已启用的工作流创建新版本");

        // 查找当前最大版本号
        List<WorkflowDefinition> sameKeyList = workflowDefinitionRepository.list(
                new LambdaQueryWrapper<WorkflowDefinition>()
                        .eq(WorkflowDefinition::getWorkflowKey, source.getWorkflowKey()));
        int maxVersion = sameKeyList.stream()
                .mapToInt(WorkflowDefinition::getVersion)
                .max()
                .orElse(0);

        // 创建新版本定义（草稿状态）
        WorkflowDefinition newDef = new WorkflowDefinition();
        newDef.setWorkflowKey(source.getWorkflowKey());
        newDef.setWorkflowName(source.getWorkflowName());
        newDef.setBizType(source.getBizType());
        newDef.setVersion(maxVersion + 1);
        newDef.setOrchestrationEnabled(source.getOrchestrationEnabled());
        newDef.setStatus(Boolean.FALSE);
        workflowDefinitionRepository.save(newDef);
        Long newWorkflowId = newDef.getId();

        // 复制触发规则
        WorkflowTrigger sourceTrigger = workflowTriggerRepository.getByWorkflowId(workflowId);
        if (sourceTrigger != null) {
            WorkflowTrigger newTrigger = new WorkflowTrigger();
            newTrigger.setWorkflowId(newWorkflowId);
            newTrigger.setTriggerType(sourceTrigger.getTriggerType());
            newTrigger.setStartModelCode(sourceTrigger.getStartModelCode());
            newTrigger.setTriggerNodeKey(sourceTrigger.getTriggerNodeKey());
            newTrigger.setBusinessKeyCode(sourceTrigger.getBusinessKeyCode());
            newTrigger.setBusinessKeyName(sourceTrigger.getBusinessKeyName());
            newTrigger.setBusinessKeyExpr(sourceTrigger.getBusinessKeyExpr());
            newTrigger.setBusinessNameExpr(sourceTrigger.getBusinessNameExpr());
            newTrigger.setPriority(sourceTrigger.getPriority());
            newTrigger.setStatus(Boolean.TRUE);
            workflowTriggerRepository.save(newTrigger);
        }

        // 复制节点（连线和节点引用的是 nodeKey，不需要 id 映射）
        List<WorkflowNode> sourceNodes = workflowNodeRepository.listByWorkflowId(workflowId);
        for (WorkflowNode node : sourceNodes) {
            WorkflowNode newNode = new WorkflowNode();
            newNode.setWorkflowId(newWorkflowId);
            newNode.setNodeKey(node.getNodeKey());
            newNode.setNodeName(node.getNodeName());
            newNode.setNodeType(node.getNodeType());
            newNode.setSourceModelCode(node.getSourceModelCode());
            newNode.setSourceModelName(node.getSourceModelName());
            newNode.setRunMode(node.getRunMode());
            newNode.setRetryPolicy(node.getRetryPolicy());
            newNode.setTimeoutSeconds(node.getTimeoutSeconds());
            newNode.setFailStrategy(node.getFailStrategy());
            newNode.setSort(node.getSort());
            newNode.setStatus(node.getStatus());
            workflowNodeRepository.save(newNode);
        }

        // 复制上下文字段
        List<WorkflowContextField> sourceFields = workflowContextFieldRepository.listByWorkflowId(workflowId);
        for (WorkflowContextField field : sourceFields) {
            WorkflowContextField newField = new WorkflowContextField();
            newField.setWorkflowId(newWorkflowId);
            newField.setFieldKey(field.getFieldKey());
            newField.setFieldName(field.getFieldName());
            newField.setSourceExpr(field.getSourceExpr());
            newField.setExtractSource(field.getExtractSource());
            newField.setRequiredFlag(field.getRequiredFlag());
            newField.setSearchable(field.getSearchable());
            newField.setSensitiveFlag(field.getSensitiveFlag());
            newField.setDefaultValue(field.getDefaultValue());
            newField.setSort(field.getSort());
            newField.setStatus(field.getStatus());
            workflowContextFieldRepository.save(newField);
        }

        // 复制连线
        List<WorkflowEdge> sourceEdges = workflowEdgeRepository.listByWorkflowId(workflowId);
        for (WorkflowEdge edge : sourceEdges) {
            WorkflowEdge newEdge = new WorkflowEdge();
            newEdge.setWorkflowId(newWorkflowId);
            newEdge.setFromNodeKey(edge.getFromNodeKey());
            newEdge.setToNodeKey(edge.getToNodeKey());
            newEdge.setConditionExpr(edge.getConditionExpr());
            newEdge.setStatus(edge.getStatus());
            workflowEdgeRepository.save(newEdge);
        }

        log.info("创建工作流新版本成功，workflowKey={}, oldVersion={}, newVersion={}, newWorkflowId={}",
                source.getWorkflowKey(), source.getVersion(), newDef.getVersion(), newWorkflowId);
        return newWorkflowId;
    }

    /**
     * 工作流配置校验：校验定义、节点、上下文字段、触发规则、连线及源模型路由唯一性，校验通过后自动启用并预热路由
     *
     * @param workflowId: 工作流ID
     * @return WorkflowConfigValidateVO 校验结果
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public WorkflowConfigValidateVO validateConfig(Long workflowId) {
        ArgumentAssert.notNull(workflowId, "工作流ID不能为空");
        WorkflowConfigValidateVO result = new WorkflowConfigValidateVO();
        WorkflowDefinition definition = workflowDefinitionRepository.getById(workflowId);
        if (definition == null) {
            return result.addError("工作流定义不存在")
                    .setPassed(Boolean.FALSE)
                    .setSummary("工作流配置校验未通过");
        }

        validateDefinition(definition, result);
        List<WorkflowNode> nodes = workflowNodeRepository.listByWorkflowId(workflowId);
        List<WorkflowContextField> contextFields = workflowContextFieldRepository.listByWorkflowId(workflowId);
        List<WorkflowTrigger> triggers = workflowTriggerRepository.list(new LambdaQueryWrapper<WorkflowTrigger>()
                .eq(WorkflowTrigger::getWorkflowId, workflowId));
        List<WorkflowEdge> edges = workflowEdgeRepository.listByWorkflowId(workflowId);

        Map<String, WorkflowNode> nodeMap = nodes.stream()
                .filter(node -> StringUtils.isNotBlank(node.getNodeKey()))
                .collect(Collectors.toMap(WorkflowNode::getNodeKey, Function.identity(), (left, right) -> left));
        Map<String, WorkflowContextField> contextFieldMap = contextFields.stream()
                .filter(field -> StringUtils.isNotBlank(field.getFieldKey()))
                .collect(Collectors.toMap(WorkflowContextField::getFieldKey, Function.identity(), (left, right) -> left));

        validateNodes(nodes, result);
        validateSourceModelRouteUnique(workflowId, nodes, result);
        validateContextFields(contextFields, result);
        validateTriggers(triggers, nodeMap, contextFieldMap, result);
        validateEdges(definition, edges, nodeMap, result);

        boolean passed = result.getErrors().isEmpty();
        if (passed) {
            try {
                if (!Boolean.TRUE.equals(definition.getStatus())) {
                    // 启用新版本前，停用同 workflowKey 的其他已启用版本
                    deactivateOtherVersions(definition);
                    definition.setStatus(Boolean.TRUE);
                    workflowDefinitionRepository.updateById(definition);
                }
                workflowRuntimeRouteService.clearTenantRouteCache();
                workflowRuntimeRouteService.warmUpWorkflowRoute(workflowId);
            } catch (Exception e) {
                log.error("工作流配置校验通过后预热运行期路由失败，workflowId={}", workflowId, e);
                result.addError("工作流运行期路由预热失败：" + e.getMessage());
                passed = false;
            }
        }
        result.setPassed(passed);
        result.setSummary(passed ? "工作流配置校验通过" : "工作流配置校验未通过");
        return result;
    }

    /**
     * 启用新版本前停用同 workflowKey 的其他已启用版本
     *
     * @param activeDefinition: 待启用的工作流定义
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void deactivateOtherVersions(WorkflowDefinition activeDefinition) {
        List<WorkflowDefinition> sameKeyDefinitions = workflowDefinitionRepository.list(
                new LambdaQueryWrapper<WorkflowDefinition>()
                        .eq(WorkflowDefinition::getWorkflowKey, activeDefinition.getWorkflowKey())
                        .eq(WorkflowDefinition::getStatus, Boolean.TRUE)
                        .ne(WorkflowDefinition::getId, activeDefinition.getId()));
        for (WorkflowDefinition old : sameKeyDefinitions) {
            old.setStatus(Boolean.FALSE);
            workflowDefinitionRepository.updateById(old);
            log.info("停用旧版本工作流，workflowKey={}, oldVersion={}, newVersion={}",
                    old.getWorkflowKey(), old.getVersion(), activeDefinition.getVersion());
        }
    }

    /**
     * 校验工作流定义基础字段：workflowKey/workflowName/bizType 非空
     *
     * @param definition: 工作流定义
     * @param result:     校验结果
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void validateDefinition(WorkflowDefinition definition, WorkflowConfigValidateVO result) {
        if (StringUtils.isBlank(definition.getWorkflowKey())) {
            result.addError("工作流唯一标识不能为空");
        }
        if (StringUtils.isBlank(definition.getWorkflowName())) {
            result.addError("工作流名称不能为空");
        }
        if (StringUtils.isBlank(definition.getBizType())) {
            result.addError("业务类型不能为空");
        }
    }

    /**
     * 校验节点列表：非空、编码不重复、必须包含开始/任务/结束节点、节点关键字段非空
     *
     * @param nodes:  节点列表
     * @param result: 校验结果
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void validateNodes(List<WorkflowNode> nodes, WorkflowConfigValidateVO result) {
        if (nodes.isEmpty()) {
            result.addError("至少需要配置一个启用的节点定义");
            return;
        }
        Set<String> duplicateNodeKeys = findDuplicateKeys(nodes.stream()
                .map(WorkflowNode::getNodeKey)
                .filter(StringUtils::isNotBlank)
                .toList());
        if (!duplicateNodeKeys.isEmpty()) {
            result.addError("节点编码重复：" + String.join("、", duplicateNodeKeys));
        }
        Set<String> nodeTypes = nodes.stream()
                .map(WorkflowNode::getNodeType)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toSet());
        if (!nodeTypes.contains(NODE_TYPE_START)) {
            result.addError("节点定义必须包含开始节点");
        }
        if (!nodeTypes.contains(NODE_TYPE_TASK)) {
            result.addError("节点定义必须包含任务节点");
        }
        if (!nodeTypes.contains(NODE_TYPE_END)) {
            result.addError("节点定义必须包含结束节点");
        }
        nodes.forEach(node -> {
            String nodeName = StringUtils.defaultIfBlank(node.getNodeName(), node.getNodeKey());
            if (StringUtils.isBlank(node.getNodeKey())) {
                result.addError("存在节点编码为空的节点");
            }
            if (StringUtils.isBlank(node.getNodeType())) {
                result.addError(nodeName + " 的节点类型不能为空");
            }
            if (StringUtils.isBlank(node.getSourceModelCode())) {
                result.addError(nodeName + " 未选择API模型");
            }
        });
    }

    /**
     * 校验上下文字段列表：非空、编码不重复、字段编码/名称/取值表达式非空
     *
     * @param contextFields: 上下文字段列表
     * @param result:        校验结果
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void validateContextFields(List<WorkflowContextField> contextFields, WorkflowConfigValidateVO result) {
        if (contextFields.isEmpty()) {
            result.addError("至少需要配置一个启用的上下文字段");
            return;
        }
        Set<String> duplicateFieldKeys = findDuplicateKeys(contextFields.stream()
                .map(WorkflowContextField::getFieldKey)
                .filter(StringUtils::isNotBlank)
                .toList());
        if (!duplicateFieldKeys.isEmpty()) {
            result.addError("上下文字段编码重复：" + String.join("、", duplicateFieldKeys));
        }
        contextFields.forEach(field -> {
            String fieldName = StringUtils.defaultIfBlank(field.getFieldName(), field.getFieldKey());
            if (StringUtils.isBlank(field.getFieldKey())) {
                result.addError("存在字段编码为空的上下文字段");
            }
            if (StringUtils.isBlank(field.getFieldName())) {
                result.addWarning(fieldName + " 的字段名称为空，将使用字段编码展示");
            }
            if (StringUtils.isBlank(field.getSourceExpr())) {
                result.addError(fieldName + " 的取值表达式不能为空");
            }
        });
    }

    /**
     * 校验触发规则列表：必须有且仅有一条、必须启用，并委托 {@link #validateTrigger} 校验单条规则
     *
     * @param triggers:        触发规则列表
     * @param nodeMap:         节点编码映射
     * @param contextFieldMap: 上下文字段编码映射
     * @param result:          校验结果
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void validateTriggers(List<WorkflowTrigger> triggers,
                                  Map<String, WorkflowNode> nodeMap,
                                  Map<String, WorkflowContextField> contextFieldMap,
                                  WorkflowConfigValidateVO result) {
        if (triggers.isEmpty()) {
            result.addError("需要配置一条触发规则");
            return;
        }
        if (triggers.size() > 1) {
            result.addError("每个工作流定义只能配置一条触发规则");
            return;
        }
        WorkflowTrigger trigger = triggers.getFirst();
        if (!Boolean.TRUE.equals(trigger.getStatus())) {
            result.addError("触发规则必须启用");
        }
        validateTrigger(trigger, nodeMap, contextFieldMap, result);
    }

    /**
     * 校验单条触发规则：触发类型/节点非空、触发节点为开始节点、开始模型一致、业务标识字段存在且取值表达式非空
     *
     * @param trigger:         触发规则
     * @param nodeMap:         节点编码映射
     * @param contextFieldMap: 上下文字段编码映射
     * @param result:          校验结果
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void validateTrigger(WorkflowTrigger trigger,
                                 Map<String, WorkflowNode> nodeMap,
                                 Map<String, WorkflowContextField> contextFieldMap,
                                 WorkflowConfigValidateVO result) {
        if (StringUtils.isBlank(trigger.getTriggerType())) {
            result.addError("触发类型不能为空");
        }
        if (StringUtils.isBlank(trigger.getTriggerNodeKey())) {
            result.addError("触发节点不能为空");
            return;
        }
        WorkflowNode triggerNode = nodeMap.get(trigger.getTriggerNodeKey());
        if (triggerNode == null) {
            result.addError("触发节点不存在或未启用：" + trigger.getTriggerNodeKey());
        } else if (!NODE_TYPE_START.equals(triggerNode.getNodeType())) {
            result.addError("触发节点必须是开始节点：" + trigger.getTriggerNodeKey());
        } else if (!Objects.equals(trigger.getStartModelCode(), triggerNode.getSourceModelCode())) {
            result.addError("触发规则开始节点模型与开始节点API模型不一致");
        }
        WorkflowContextField businessKeyField = contextFieldMap.get(trigger.getBusinessKeyCode());
        if (businessKeyField == null) {
            result.addError("业务标识字段不存在或未启用：" + StringUtils.defaultString(trigger.getBusinessKeyCode(), ""));
        } else if (StringUtils.isBlank(businessKeyField.getSourceExpr())) {
            result.addError("业务标识字段取值表达式不能为空：" + trigger.getBusinessKeyCode());
        }
        if (StringUtils.isBlank(trigger.getBusinessKeyName())) {
            result.addError("触发规则业务标识名称不能为空");
        }
        if (StringUtils.isBlank(trigger.getBusinessKeyExpr())) {
            result.addError("触发规则业务标识取值表达式不能为空");
        }
    }

    /**
     * 校验源API模型路由唯一：工作流内节点模型不重复，且未被其他已启用工作流使用
     *
     * @param workflowId: 工作流ID
     * @param nodes:      节点列表
     * @param result:     校验结果
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void validateSourceModelRouteUnique(Long workflowId,
                                                List<WorkflowNode> nodes,
                                                WorkflowConfigValidateVO result) {
        List<String> sourceModelCodes = nodes.stream()
                .map(WorkflowNode::getSourceModelCode)
                .filter(StringUtils::isNotBlank)
                .toList();
        Set<String> duplicateSourceModels = findDuplicateKeys(sourceModelCodes);
        if (!duplicateSourceModels.isEmpty()) {
            result.addError("同一工作流内节点API模型重复：" + String.join("、", duplicateSourceModels));
        }
        if (sourceModelCodes.isEmpty()) {
            return;
        }
        List<WorkflowNode> conflictNodes = workflowNodeRepository.list(new LambdaQueryWrapper<WorkflowNode>()
                .in(WorkflowNode::getSourceModelCode, sourceModelCodes)
                .eq(WorkflowNode::getStatus, Boolean.TRUE)
                .ne(WorkflowNode::getWorkflowId, workflowId));
        List<String> conflictModelCodes = conflictNodes.stream()
                .filter(node -> {
                    WorkflowDefinition definition = workflowDefinitionRepository.getById(node.getWorkflowId());
                    return definition != null && Boolean.TRUE.equals(definition.getStatus());
                })
                .map(WorkflowNode::getSourceModelCode)
                .distinct()
                .toList();
        if (!conflictModelCodes.isEmpty()) {
            result.addError("节点API模型已被其他启用工作流使用：" + String.join("、", conflictModelCodes));
        }
    }

    /**
     * 校验连线：起止节点存在且不指向自身、连线无环、START 可达所有非开始节点且可达结束节点
     *
     * @param definition: 工作流定义
     * @param edges:      连线列表
     * @param nodeMap:    节点编码映射
     * @param result:     校验结果
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void validateEdges(WorkflowDefinition definition,
                               List<WorkflowEdge> edges,
                               Map<String, WorkflowNode> nodeMap,
                               WorkflowConfigValidateVO result) {
        if (!Boolean.TRUE.equals(definition.getOrchestrationEnabled())) {
            return;
        }
        if (edges.isEmpty()) {
            result.addError("已启用节点连线编排，至少需要配置一条启用的节点连线");
            return;
        }
        edges.forEach(edge -> {
            if (!nodeMap.containsKey(edge.getFromNodeKey())) {
                result.addError("节点连线起始节点不存在或未启用：" + StringUtils.defaultString(edge.getFromNodeKey(), ""));
            }
            if (!nodeMap.containsKey(edge.getToNodeKey())) {
                result.addError("节点连线目标节点不存在或未启用：" + StringUtils.defaultString(edge.getToNodeKey(), ""));
            }
            if (Objects.equals(edge.getFromNodeKey(), edge.getToNodeKey())) {
                result.addError("节点连线不能指向自身：" + StringUtils.defaultString(edge.getFromNodeKey(), ""));
            }
        });
        // 构建邻接表
        Map<String, List<String>> adjacency = nodeMap.keySet().stream()
                .collect(Collectors.toMap(Function.identity(), k -> new ArrayList<>()));
        edges.stream()
                .filter(edge -> nodeMap.containsKey(edge.getFromNodeKey()) && nodeMap.containsKey(edge.getToNodeKey()))
                .forEach(edge -> adjacency.get(edge.getFromNodeKey()).add(edge.getToNodeKey()));
        // 环检测
        if (hasCycle(adjacency)) {
            result.addError("节点连线存在环路，请检查连线配置");
        }
        // START 可达性校验
        String startNodeKey = nodeMap.values().stream()
                .filter(node -> NODE_TYPE_START.equals(node.getNodeType()))
                .map(WorkflowNode::getNodeKey)
                .findFirst()
                .orElse(null);
        if (startNodeKey != null) {
            Set<String> reachable = reachableNodes(startNodeKey, adjacency);
            nodeMap.values().stream()
                    .filter(node -> !NODE_TYPE_START.equals(node.getNodeType()))
                    .filter(node -> !reachable.contains(node.getNodeKey()))
                    .forEach(node -> result.addError("节点 " + node.getNodeKey() + " 无法从开始节点到达"));
            // END 可达性校验
            boolean endReachable = nodeMap.values().stream()
                    .filter(node -> NODE_TYPE_END.equals(node.getNodeType()))
                    .anyMatch(node -> reachable.contains(node.getNodeKey()));
            if (!endReachable) {
                result.addError("结束节点无法从开始节点到达");
            }
        }
    }

    /**
     * 基于邻接表检测有向图是否存在环
     *
     * @param adjacency: 邻接表
     * @return 存在环返回 true
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private boolean hasCycle(Map<String, List<String>> adjacency) {
        Set<String> visited = new HashSet<>();
        Set<String> onStack = new HashSet<>();
        for (String node : adjacency.keySet()) {
            if (dfsDetectCycle(node, adjacency, visited, onStack)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 深度优先遍历检测环，onStack 标记当前递归栈上的节点
     *
     * @param node:      当前节点
     * @param adjacency: 邻接表
     * @param visited:   已访问节点集合
     * @param onStack:   当前递归栈节点集合
     * @return 命中环返回 true
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private boolean dfsDetectCycle(String node, Map<String, List<String>> adjacency, Set<String> visited, Set<String> onStack) {
        if (onStack.contains(node)) {
            return true;
        }
        if (visited.contains(node)) {
            return false;
        }
        visited.add(node);
        onStack.add(node);
        for (String neighbor : adjacency.getOrDefault(node, List.of())) {
            if (dfsDetectCycle(neighbor, adjacency, visited, onStack)) {
                return true;
            }
        }
        onStack.remove(node);
        return false;
    }

    /**
     * 广度优先计算从起始节点可达的全部节点集合
     *
     * @param start:     起始节点
     * @param adjacency: 邻接表
     * @return 可达节点集合
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private Set<String> reachableNodes(String start, Map<String, List<String>> adjacency) {
        Set<String> visited = new HashSet<>();
        Deque<String> queue = new ArrayDeque<>();
        queue.add(start);
        visited.add(start);
        while (!queue.isEmpty()) {
            String current = queue.poll();
            for (String neighbor : adjacency.getOrDefault(current, List.of())) {
                if (visited.add(neighbor)) {
                    queue.add(neighbor);
                }
            }
        }
        return visited;
    }

    /**
     * 统计列表中的重复元素
     *
     * @param keys: 元素列表
     * @return 重复元素集合
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private Set<String> findDuplicateKeys(List<String> keys) {
        return keys.stream()
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
                .entrySet()
                .stream()
                .filter(entry -> entry.getValue() > 1)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }
}
