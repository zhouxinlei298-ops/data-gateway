package org.apollo.data.gateway.domain.service.workflow;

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
import org.apollo.data.gateway.application.service.workflow.WorkflowEdgeService;
import org.apollo.data.gateway.domain.convert.workflow.WorkflowEdgeConvert;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowEdgeVO;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowEdgeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTaskNodeRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowEdge;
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
 * 工作流任务节点连线服务实现。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowEdgeServiceImpl implements WorkflowEdgeService {

    private final WorkflowEdgeRepository workflowEdgeRepository;
    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final WorkflowTaskNodeRepository workflowTaskNodeRepository;
    private final WorkflowRuntimeRouteService workflowRuntimeRouteService;
    private final TransactionCacheEvictionSupport transactionCacheEvictionSupport;
    private final LockTemplate lockTemplate;
    private final DistributedLockProperties distributedLockProperties;

    /**
     * 工作流任务节点连线分页查询
     *
     * @param page: 分页入参
     * @param dto:  工作流任务节点连线DTO分页查询对象
     * @return Page<WorkflowEdgeVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public Page<WorkflowEdgeVO> page(Page<WorkflowEdge> page, WorkflowEdgeDTO dto) {
        queryPageCheck(dto);
        WorkflowEdge entity = convertPageQueryModel(dto);
        QueryWrapper<WorkflowEdge> queryWrapper = new QueryWrapper<>(entity);
        buildPageQueryWrapper(entity, queryWrapper);
        Page<WorkflowEdge> edgePage = workflowEdgeRepository.page(page, queryWrapper);
        return assignment(convertEdgeVoPage(edgePage));
    }

    /**
     * 分页条件检查
     *
     * @param dto: 工作流任务节点连线DTO对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void queryPageCheck(WorkflowEdgeDTO dto) {
    }

    /**
     * 分页查询模型转换
     *
     * @param dto: 工作流任务节点连线DTO对象
     * @return WorkflowEdge
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowEdge convertPageQueryModel(WorkflowEdgeDTO dto) {
        return WorkflowEdgeConvert.INSTANCE.convertWorkflowEdge(dto);
    }

    /**
     * 构建分页查询条件
     *
     * @param entity:       工作流任务节点连线
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void buildPageQueryWrapper(WorkflowEdge entity, QueryWrapper<WorkflowEdge> queryWrapper) {
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<WorkflowEdgeVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private Page<WorkflowEdgeVO> convertEdgeVoPage(Page<WorkflowEdge> page) {
        return WorkflowEdgeConvert.INSTANCE.convertWorkflowEdgeVoPage(page);
    }

    /**
     * 分页,增强返回参数追加
     *
     * @param voPage: 分页显示VO
     * @return Page<WorkflowEdgeVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private Page<WorkflowEdgeVO> assignment(Page<WorkflowEdgeVO> voPage) {
        return voPage;
    }

    /**
     * 工作流任务节点连线列表查询
     *
     * @param dto: 工作流任务节点连线DTO查询对象
     * @return List<WorkflowEdgeVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public List<WorkflowEdgeVO> list(WorkflowEdgeDTO dto) {
        queryListCheck(dto);
        WorkflowEdge entity = convertListQueryModel(dto);
        QueryWrapper<WorkflowEdge> queryWrapper = new QueryWrapper<>(entity);
        buildListQueryWrapper(entity, queryWrapper);
        List<WorkflowEdge> edgeList = workflowEdgeRepository.list(queryWrapper);
        return assignment(convertEdgeVoList(edgeList));
    }

    /**
     * 集合条件检查
     *
     * @param dto: 工作流任务节点连线DTO对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void queryListCheck(WorkflowEdgeDTO dto) {
    }

    /**
     * 列表查询模型转换
     *
     * @param dto: 工作流任务节点连线DTO对象
     * @return WorkflowEdge
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowEdge convertListQueryModel(WorkflowEdgeDTO dto) {
        return WorkflowEdgeConvert.INSTANCE.convertWorkflowEdge(dto);
    }

    /**
     * 构建列表查询条件
     *
     * @param entity:       工作流任务节点连线
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void buildListQueryWrapper(WorkflowEdge entity, QueryWrapper<WorkflowEdge> queryWrapper) {
    }

    /**
     * 列表显示模型转换
     *
     * @param list: 工作流任务节点连线列表
     * @return List<WorkflowEdgeVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private List<WorkflowEdgeVO> convertEdgeVoList(List<WorkflowEdge> list) {
        return WorkflowEdgeConvert.INSTANCE.convertWorkflowEdgeVoList(list);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param voList: 工作流任务节点连线VO列表
     * @return List<WorkflowEdgeVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private List<WorkflowEdgeVO> assignment(List<WorkflowEdgeVO> voList) {
        return voList;
    }

    /**
     * 工作流任务节点连线详情查询
     *
     * @param id: id
     * @return WorkflowEdgeVO
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public WorkflowEdgeVO getById(Long id) {
        WorkflowEdge entity = workflowEdgeRepository.getById(id);
        return assignment(convertEdgeVo(entity));
    }

    /**
     * 详情显示模型转换
     *
     * @param entity: 工作流任务节点连线
     * @return WorkflowEdgeVO
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowEdgeVO convertEdgeVo(WorkflowEdge entity) {
        return WorkflowEdgeConvert.INSTANCE.convertWorkflowEdgeVo(entity);
    }

    /**
     * 单条,增强返回参数追加
     *
     * @param vo: 工作流任务节点连线VO
     * @return WorkflowEdgeVO
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowEdgeVO assignment(WorkflowEdgeVO vo) {
        return vo;
    }

    /**
     * 新增工作流任务节点连线
     *
     * @param saveDTO 工作流任务节点连线新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    @DistributedLock(
            name = "workflow-node-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).workflowNodeKey(#saveDTO.getWorkflowId())",
            expire = 30_000,
            acquireTimeout = 3_000,
            failureStrategy = ManagementLockFailureStrategy.class
    )
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(WorkflowEdgeSaveDTO saveDTO) {
        saveCheck(saveDTO);
        WorkflowEdge entity = convertSaveModel(saveDTO);
        boolean result = workflowEdgeRepository.save(entity);
        if (result) {
            afterSave(entity);
        }
        return result;
    }

    /**
     * 保存检查
     *
     * @param saveDTO: 工作流任务节点连线保存Dto
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void saveCheck(WorkflowEdgeSaveDTO saveDTO) {
        assertWorkflowNotEnabled(saveDTO.getWorkflowId());
        checkConfig(saveDTO.getWorkflowId(), saveDTO.getFromNodeKey(), saveDTO.getToNodeKey());
        if (saveDTO.getStatus() == null) {
            saveDTO.setStatus(Boolean.TRUE);
        }
    }

    /**
     * 新增模型转换
     *
     * @param saveDTO: 工作流任务节点连线保存Dto
     * @return WorkflowEdge
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowEdge convertSaveModel(WorkflowEdgeSaveDTO saveDTO) {
        return WorkflowEdgeConvert.INSTANCE.convertWorkflowEdge(saveDTO);
    }

    /**
     * 新增后处理：失效连线列表缓存及工作流路由缓存
     *
     * @param entity: 工作流任务节点连线
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void afterSave(WorkflowEdge entity) {
        transactionCacheEvictionSupport.evictAfterCommit("保存工作流连线后失效列表与路由缓存", () -> {
            workflowEdgeRepository.clearListCache(entity.getWorkflowId());
            workflowRuntimeRouteService.clearAllRouteCache();
        });
    }

    /**
     * 修改工作流任务节点连线
     *
     * @param updateDTO 工作流任务节点连线修改对象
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
    public boolean updateById(WorkflowEdgeUpdateDTO updateDTO) {
        updateCheck(updateDTO);
        WorkflowEdge oldEntity = workflowEdgeRepository.getById(updateDTO.getId());
        WorkflowEdge entity = convertUpdateModel(updateDTO);
        LambdaUpdateWrapper<WorkflowEdge> updateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(entity, updateWrapper);
        boolean result = workflowEdgeRepository.update(entity, updateWrapper);
        if (result) {
            afterUpdate(entity, oldEntity);
        }
        return result;
    }

    /**
     * 更新检查
     *
     * @param updateDTO: 工作流任务节点连线更新对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void updateCheck(WorkflowEdgeUpdateDTO updateDTO) {
        ArgumentAssert.notNull(updateDTO.getId(), "id不能为空");
        assertWorkflowNotEnabled(updateDTO.getWorkflowId());
        checkConfig(updateDTO.getWorkflowId(), updateDTO.getFromNodeKey(), updateDTO.getToNodeKey());
    }

    /**
     * 修改模型转换
     *
     * @param updateDTO: 工作流任务节点连线更新对象
     * @return WorkflowEdge
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowEdge convertUpdateModel(WorkflowEdgeUpdateDTO updateDTO) {
        return WorkflowEdgeConvert.INSTANCE.convertWorkflowEdge(updateDTO);
    }

    /**
     * 构建修改条件
     *
     * @param entity:        工作流任务节点连线
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void buildUpdateWrapper(WorkflowEdge entity, LambdaUpdateWrapper<WorkflowEdge> updateWrapper) {
        updateWrapper.eq(WorkflowEdge::getId, entity.getId());
    }

    /**
     * 修改后处理：失效连线列表缓存及工作流路由缓存（覆盖新旧所属工作流）
     *
     * @param entity:    工作流任务节点连线
     * @param oldEntity: 修改前的工作流任务节点连线
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void afterUpdate(WorkflowEdge entity, WorkflowEdge oldEntity) {
        transactionCacheEvictionSupport.evictAfterCommit("更新工作流连线后失效列表与路由缓存", () -> {
            if (oldEntity != null) {
                workflowEdgeRepository.clearListCache(oldEntity.getWorkflowId());
            }
            workflowEdgeRepository.clearListCache(entity.getWorkflowId());
            workflowRuntimeRouteService.clearAllRouteCache();
        });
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
        WorkflowEdge entity = workflowEdgeRepository.getById(id);
        deleteCheck(entity);
        LockInfo lockInfo = acquireWorkflowNodeLock(entity.getWorkflowId());
        if (lockInfo == null) {
            throw new IllegalArgumentException("配置正在被其他操作处理，请稍后重试");
        }
        try {
            boolean result = workflowEdgeRepository.removeById(id);
            if (result) {
                afterDelete(entity);
            }
            return result;
        } finally {
            lockTemplate.releaseLock(lockInfo);
        }
    }

    /**
     * 删除检查
     *
     * @param entity: 工作流任务节点连线
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void deleteCheck(WorkflowEdge entity) {
        ArgumentAssert.notNull(entity, "配置不存在，无法删除");
        assertWorkflowNotEnabled(entity.getWorkflowId());
    }

    /**
     * 删除后处理：失效连线列表缓存及工作流路由缓存
     *
     * @param entity: 工作流任务节点连线
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void afterDelete(WorkflowEdge entity) {
        transactionCacheEvictionSupport.evictAfterCommit("删除工作流连线后失效列表与路由缓存", () -> {
            workflowEdgeRepository.clearListCache(entity.getWorkflowId());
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
        if (workflowId == null) {
            return;
        }
        WorkflowDefinition definition = workflowDefinitionRepository.getById(workflowId);
        if (definition != null && Boolean.TRUE.equals(definition.getStatus())) {
            ArgumentAssert.isTrue(false, "工作流已启用，配置已锁定，请创建新版本后修改");
        }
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
     * 连线配置校验：校验工作流定义存在、起止节点非空、不能相同且均存在
     *
     * @param workflowId:  工作流ID
     * @param fromNodeKey: 起始节点编码
     * @param toNodeKey:   目标节点编码
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void checkConfig(Long workflowId, String fromNodeKey, String toNodeKey) {
        ArgumentAssert.notNull(workflowId, "工作流ID不能为空");
        ArgumentAssert.notNull(workflowDefinitionRepository.getById(workflowId), "工作流定义不存在");
        ArgumentAssert.notEmpty(fromNodeKey, "起始节点编码不能为空");
        ArgumentAssert.notEmpty(toNodeKey, "目标节点编码不能为空");
        ArgumentAssert.isFalse(fromNodeKey.equals(toNodeKey), "起始节点和目标节点不能相同");
        ArgumentAssert.notNull(workflowTaskNodeRepository.getByWorkflowIdAndNodeKey(workflowId, fromNodeKey), "起始节点不存在");
        ArgumentAssert.notNull(workflowTaskNodeRepository.getByWorkflowIdAndNodeKey(workflowId, toNodeKey), "目标节点不存在");
    }
}
