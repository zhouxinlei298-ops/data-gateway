package org.apollo.data.gateway.domain.service.workflow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.lock.executor.LockExecutor;
import com.github.sparkzxl.lock.LockInfo;
import com.github.sparkzxl.lock.LockTemplate;
import com.github.sparkzxl.lock.annotation.DistributedLock;
import com.github.sparkzxl.lock.autoconfigure.DistributedLockProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.workflow.WorkflowTriggerService;
import org.apollo.data.gateway.domain.convert.workflow.WorkflowTriggerConvert;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowTriggerVO;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTaskNodeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTriggerRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.cache.TransactionCacheEvictionSupport;
import org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockFailureStrategy;
import org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys;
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
    private final WorkflowRuntimeRouteService workflowRuntimeRouteService;
    private final TransactionCacheEvictionSupport transactionCacheEvictionSupport;
    private final LockTemplate lockTemplate;
    private final DistributedLockProperties distributedLockProperties;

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

    @Override
    @DistributedLock(
            name = "workflow-node-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).workflowNodeKey(#saveDto.getWorkflowId())",
            expire = 30_000,
            acquireTimeout = 3_000,
            failureStrategy = ManagementLockFailureStrategy.class
    )
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(WorkflowTriggerSaveDTO saveDto) {
        saveCheck(saveDto);
        WorkflowTrigger entity = convertSaveModel(saveDto);
        String startModelCode = saveDto.getStartModelCode();
        String startModelName = saveDto.getStartModelName();
        entity.setTriggerNodeKey(startModelCode);
        boolean result = workflowTriggerRepository.save(entity);
        if (result) {
            syncStartNode(entity, startModelCode, startModelName);
            afterClear(entity);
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
        Long workflowId = saveDTO.getWorkflowId();
        ArgumentAssert.notNull(workflowId, "工作流ID不能为空");
        assertWorkflowNotEnabled(workflowId);
        if (saveDTO.getPriority() == null) {
            saveDTO.setPriority(0);
        }
        if (saveDTO.getStatus() == null) {
            saveDTO.setStatus(Boolean.TRUE);
        }
        ArgumentAssert.notNull(workflowDefinitionRepository.getById(workflowId), "工作流定义不存在");
        checkParamConfig(workflowId, saveDTO.getTriggerType(), saveDTO.getStartModelCode(), saveDTO.getStartModelName(), saveDTO.getBusinessKeyCode(), saveDTO.getBusinessKeyName(), saveDTO.getBusinessKeyExpr(), null);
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
     * 修改工作流触发规则
     *
     * @param updateDTO 工作流触发规则修改对象
     * @return boolean
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    @DistributedLock(
            name = "workflow-node-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).workflowNodeKey(#updateDTO.getWorkflowId())",
            expire = 30_000,
            acquireTimeout = 3_000,
            failureStrategy = ManagementLockFailureStrategy.class
    )
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(WorkflowTriggerUpdateDTO updateDTO) {
        updateCheck(updateDTO);
        WorkflowTrigger entity = convertUpdateModel(updateDTO);
        LambdaUpdateWrapper<WorkflowTrigger> updateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(entity, updateWrapper);
        String startModelCode = updateDTO.getStartModelCode();
        String startModelName = updateDTO.getStartModelName();
        entity.setTriggerNodeKey(startModelCode);
        boolean result = workflowTriggerRepository.update(entity, updateWrapper);
        if (result) {
            syncStartNode(entity, startModelCode, startModelName);
            afterClear(entity);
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
        Long workflowId = updateDTO.getWorkflowId();
        ArgumentAssert.notNull(workflowId, "工作流ID不能为空");
        assertWorkflowNotEnabled(workflowId);
        checkParamConfig(workflowId, updateDTO.getTriggerType(), updateDTO.getStartModelCode(), updateDTO.getStartModelName(), updateDTO.getBusinessKeyCode(), updateDTO.getBusinessKeyName(), updateDTO.getBusinessKeyExpr(), updateDTO.getId());
        checkSingleTrigger(workflowId, updateDTO.getId());
    }

    /**
     *
     * @param workflowId      工作流Id
     * @param triggerType     触发类型
     * @param startModelCode  开始节点模型编码
     * @param startModelName  开始节点模型名称
     * @param businessKeyCode 业务标识编码
     * @param businessKeyName 业务标识名称
     * @param businessKeyExpr 业务标识取值表达式
     */
    private void checkParamConfig(Long workflowId,
                                  String triggerType,
                                  String startModelCode,
                                  String startModelName,
                                  String businessKeyCode,
                                  String businessKeyName,
                                  String businessKeyExpr,
                                  Long currentId) {
        ArgumentAssert.notEmpty(triggerType, "触发类型不能为空");
        ArgumentAssert.notEmpty(startModelCode, "开始节点数据模型编码不能为空");
        ArgumentAssert.notEmpty(startModelName, "开始节点数据模型名称不能为空");
        ArgumentAssert.notEmpty(businessKeyCode, "业务标识编码不能为空");
        ArgumentAssert.notEmpty(businessKeyName, "业务标识名称不能为空");
        ArgumentAssert.notEmpty(businessKeyExpr, "业务标识取值表达式不能为空");
        checkSingleTrigger(workflowId, currentId);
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
        LockInfo lockInfo = acquireWorkflowNodeLock(entity.getWorkflowId());
        if (lockInfo == null) {
            throw new IllegalArgumentException("配置正在被其他操作处理，请稍后重试");
        }
        try {
            boolean result = workflowTriggerRepository.removeById(id);
            if (result) {
                afterClear(entity);
            }
            return result;
        } finally {
            lockTemplate.releaseLock(lockInfo);
        }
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
    private void afterClear(WorkflowTrigger entity) {
        transactionCacheEvictionSupport.evictAfterCommit("保存/删除工作流触发规则后失效列表与路由缓存", () -> {
            workflowTriggerRepository.clearTriggerListCache();
            workflowTaskNodeRepository.clearListCache(entity.getWorkflowId());
            workflowRuntimeRouteService.clearAllRouteCache();
        });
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
        WorkflowDefinition definition = workflowDefinitionRepository.getById(workflowId);
        ArgumentAssert.isFalse(definition != null && Boolean.TRUE.equals(definition.getStatus()), "工作流已启用，配置已锁定，请创建新版本后修改");
    }

    /**
     * 按工作流ID获取工作流子表节点级写锁。
     * <p>删除入口只有行 id，锁键依赖查库得到的工作流ID，无法用 {@link DistributedLock}
     * 注解 SpEL 表达；编程式加锁与注解共用 {@link LockTemplate} 与同一键结构
     * （{@code lock:workflow-node-write#workflow-node:{workflowId}}），保证与 save/update 互斥。</p>
     *
     * @param workflowId 工作流ID
     * @return 锁信息；获取失败返回 null
     */
    private LockInfo acquireWorkflowNodeLock(Long workflowId) {
        String key = distributedLockProperties.getLockKeyPrefix() + ":" + "workflow-node-write"
                + "#" + ManagementLockKeys.workflowNodeKey(workflowId);
        return lockTemplate.lock(key, 30_000L, 3_000L, LockExecutor.class);
    }

    /**
     * 触发规则配置校验：校验工作流定义存在、触发类型/节点编码/入口模型/业务标识非空
     *
     * @param workflowId:       工作流ID
     * @param triggerType:      触发类型
     * @param startModelCode:   开始节点模型编码
     * @param businessKeyCode:  业务标识编码
     * @param businessKeyName:  业务标识名称
     * @param businessKeyExpr:  业务标识取值表达式
     * @author zhouxinlei
     * @since 2026-06-19
     */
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
     * START 节点是触发规则在编排图中的投影，由触发规则统一创建和维护。
     */
    private void syncStartNode(WorkflowTrigger trigger, String triggerNodeKey, String triggerNodeName) {
        // 查当前工作流已有的 START 节点
        WorkflowTaskNode existStartNode = workflowTaskNodeRepository.getOne(new LambdaQueryWrapper<WorkflowTaskNode>()
                .eq(WorkflowTaskNode::getWorkflowId, trigger.getWorkflowId())
                .eq(WorkflowTaskNode::getNodeType, WorkflowNodeTypeEnum.START.getCode())
                .last("LIMIT 1"));
        if (existStartNode != null && triggerNodeKey.equals(existStartNode.getNodeKey())) {
            // START 节点存在且 nodeKey 未变更，无需更新
            return;
        }
        // 不存在 START 节点，或 triggerNodeKey 已变更：先删除旧节点再新建
        if (existStartNode != null) {
            workflowTaskNodeRepository.removeById(existStartNode.getId());
        }
        WorkflowTaskNode startNode = new WorkflowTaskNode()
                .setWorkflowId(trigger.getWorkflowId())
                .setNodeKey(triggerNodeKey)
                .setNodeName(triggerNodeName)
                .setNodeType(WorkflowNodeTypeEnum.START.getCode())
                .setSourceModelCode(trigger.getStartModelCode())
                .setSourceModelName(triggerNodeName)
                .setTimeoutSeconds(0)
                .setSort(0)
                .setStatus(Boolean.TRUE);
        workflowTaskNodeRepository.save(startNode);
    }
}
