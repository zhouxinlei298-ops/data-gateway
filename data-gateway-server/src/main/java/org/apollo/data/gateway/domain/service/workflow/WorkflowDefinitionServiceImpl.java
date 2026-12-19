package org.apollo.data.gateway.domain.service.workflow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.workflow.WorkflowDefinitionService;
import org.apollo.data.gateway.domain.convert.workflow.WorkflowDefinitionConvert;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowDefinitionDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowDefinitionSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowDefinitionUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowConfigValidateVO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowDefinitionVO;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowEdgeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTaskNodeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTriggerRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowEdge;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeRouteService;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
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
public class WorkflowDefinitionServiceImpl implements WorkflowDefinitionService {

    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final WorkflowTaskNodeRepository workflowTaskNodeRepository;
    private final WorkflowTriggerRepository workflowTriggerRepository;
    private final WorkflowEdgeRepository workflowEdgeRepository;
    private final WorkflowRuntimeRouteService workflowRuntimeRouteService;
    private final WorkflowActivationService workflowActivationService;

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
        workflowRuntimeRouteService.clearAllRouteCache();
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
        workflowRuntimeRouteService.clearAllRouteCache();
    }

    /**
     * 更新工作流定义状态：启用走 {@link WorkflowActivationService#enable}（校验+停旧版+预热路由），禁用走
     * {@link WorkflowActivationService#disable}；启用/禁用锁与事务由 WorkflowActivationService 承载
     *
     * @param id:     工作流ID
     * @param status: 目标状态
     * @return WorkflowConfigValidateVO 状态更新结果
     * @author zhouxinlei
     * @since 2026-06-30
     */
    @Override
    public WorkflowConfigValidateVO updateStatus(Long id, Boolean status) {
        ArgumentAssert.notNull(id, "工作流ID不能为空");
        ArgumentAssert.notNull(status, "工作流状态不能为空");
        WorkflowDefinition definition = workflowDefinitionRepository.getById(id);
        ArgumentAssert.notNull(definition, "工作流定义不存在");
        if (Boolean.TRUE.equals(status)) {
            return workflowActivationService.enable(definition.getWorkflowKey(), id);
        }
        return workflowActivationService.disable(definition.getWorkflowKey(), id);
    }

    /**
     * 工作流配置只读校验：委托 {@link WorkflowActivationService#validate}，不写库、不清缓存、不预热路由
     *
     * @param workflowId: 工作流ID
     * @return WorkflowConfigValidateVO 校验结果
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public WorkflowConfigValidateVO validateConfig(Long workflowId) {
        return workflowActivationService.validate(workflowId);
    }

    /**
     * 删除：同一事务内先级联删除子表（节点、连线、触发规则），再删主定义；任一步失败整体回滚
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
        // ME-2：级联清理子表，先子后主，与主表删除同事务，异常时统一回滚
        workflowTaskNodeRepository.deleteByWorkflowId(id);
        workflowEdgeRepository.deleteByWorkflowId(id);
        workflowTriggerRepository.deleteByWorkflowId(id);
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
     * 删除后处理：失效子表列表缓存与工作流路由缓存
     *
     * @param entity: 工作流定义
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void afterDelete(WorkflowDefinition entity) {
        workflowTaskNodeRepository.clearListCache(entity.getId());
        workflowEdgeRepository.clearListCache(entity.getId());
        workflowTriggerRepository.clearTriggerListCache();
        workflowRuntimeRouteService.clearAllRouteCache();
    }

    /**
     * 基于已存在的工作流定义创建新版本（草稿状态），复制触发规则、节点、连线，version+1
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
            newTrigger.setPriority(sourceTrigger.getPriority());
            newTrigger.setStatus(Boolean.TRUE);
            workflowTriggerRepository.save(newTrigger);
        }

        // 复制节点（连线和节点引用的是 nodeKey，不需要 id 映射）
        List<WorkflowTaskNode> sourceNodes = workflowTaskNodeRepository.listByWorkflowId(workflowId);
        List<WorkflowTaskNode> newNodes = new ArrayList<>(sourceNodes.size());
        for (WorkflowTaskNode node : sourceNodes) {
            WorkflowTaskNode newNode = new WorkflowTaskNode();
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
            newNodes.add(newNode);
        }
        // ME-4 批量保存：节点先收集后 saveBatch，避免逐条 INSERT
        if (CollectionUtils.isNotEmpty(newNodes)) {
            workflowTaskNodeRepository.saveBatch(newNodes);
        }

        // 复制连线
        List<WorkflowEdge> sourceEdges = workflowEdgeRepository.listByWorkflowId(workflowId);
        List<WorkflowEdge> newEdges = new ArrayList<>(sourceEdges.size());
        for (WorkflowEdge edge : sourceEdges) {
            WorkflowEdge newEdge = new WorkflowEdge();
            newEdge.setWorkflowId(newWorkflowId);
            newEdge.setFromNodeKey(edge.getFromNodeKey());
            newEdge.setToNodeKey(edge.getToNodeKey());
            newEdge.setConditionExpr(edge.getConditionExpr());
            newEdge.setStatus(edge.getStatus());
            newEdges.add(newEdge);
        }
        // ME-4 批量保存：连线先收集后 saveBatch，避免逐条 INSERT
        if (CollectionUtils.isNotEmpty(newEdges)) {
            workflowEdgeRepository.saveBatch(newEdges);
        }

        log.info("创建工作流新版本成功，workflowKey={}, oldVersion={}, newVersion={}, newWorkflowId={}",
                source.getWorkflowKey(), source.getVersion(), newDef.getVersion(), newWorkflowId);
        return newWorkflowId;
    }

}
