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
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.application.service.workflow.WorkflowTaskNodeService;
import org.apollo.data.gateway.domain.convert.workflow.WorkflowNodeConvert;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTaskNodeDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTaskNodeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTaskNodeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowTaskNodeVO;
import org.apollo.data.gateway.domain.repository.api.ModelRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTaskNodeRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Model;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.cache.TransactionCacheEvictionSupport;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeRouteService;
import org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockFailureStrategy;
import org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 工作流任务节点服务实现。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowTaskNodeServiceImpl implements WorkflowTaskNodeService {

    private final WorkflowTaskNodeRepository workflowTaskNodeRepository;
    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final ModelRepository modelRepository;
    private final WorkflowRuntimeRouteService workflowRuntimeRouteService;
    private final TransactionCacheEvictionSupport transactionCacheEvictionSupport;
    private final LockTemplate lockTemplate;
    private final DistributedLockProperties distributedLockProperties;

    /**
     * 工作流任务节点分页查询
     *
     * @param page: 分页入参
     * @param dto:  工作流任务节点DTO分页查询对象
     * @return Page<WorkflowNodeVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public Page<WorkflowTaskNodeVO> page(Page<WorkflowTaskNode> page, WorkflowTaskNodeDTO dto) {
        queryPageCheck(dto);
        WorkflowTaskNode entity = convertPageQueryModel(dto);
        QueryWrapper<WorkflowTaskNode> queryWrapper = new QueryWrapper<>(entity);
        buildPageQueryWrapper(entity, queryWrapper);
        Page<WorkflowTaskNode> nodePage = workflowTaskNodeRepository.page(page, queryWrapper);
        return assignment(convertNodeVoPage(nodePage));
    }

    /**
     * 分页条件检查
     *
     * @param dto: 工作流任务节点DTO对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void queryPageCheck(WorkflowTaskNodeDTO dto) {
    }

    /**
     * 分页查询模型转换
     *
     * @param dto: 工作流任务节点DTO对象
     * @return WorkflowNode
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowTaskNode convertPageQueryModel(WorkflowTaskNodeDTO dto) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNode(dto);
    }

    /**
     * 构建分页查询条件，默认按 sort 升序
     *
     * @param entity:       工作流任务节点
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void buildPageQueryWrapper(WorkflowTaskNode entity, QueryWrapper<WorkflowTaskNode> queryWrapper) {
        queryWrapper.lambda().orderByAsc(WorkflowTaskNode::getSort);
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<WorkflowNodeVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private Page<WorkflowTaskNodeVO> convertNodeVoPage(Page<WorkflowTaskNode> page) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNodeVoPage(page);
    }

    /**
     * 分页,增强返回参数追加
     *
     * @param voPage: 分页显示VO
     * @return Page<WorkflowNodeVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private Page<WorkflowTaskNodeVO> assignment(Page<WorkflowTaskNodeVO> voPage) {
        return voPage;
    }

    /**
     * 工作流任务节点列表查询
     *
     * @param dto: 工作流任务节点DTO查询对象
     * @return List<WorkflowNodeVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public List<WorkflowTaskNodeVO> list(WorkflowTaskNodeDTO dto) {
        queryListCheck(dto);
        WorkflowTaskNode entity = convertListQueryModel(dto);
        QueryWrapper<WorkflowTaskNode> queryWrapper = new QueryWrapper<>(entity);
        buildListQueryWrapper(entity, queryWrapper);
        List<WorkflowTaskNode> nodeList = workflowTaskNodeRepository.list(queryWrapper);
        return assignment(convertNodeVoList(nodeList));
    }

    /**
     * 集合条件检查
     *
     * @param dto: 工作流任务节点DTO对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void queryListCheck(WorkflowTaskNodeDTO dto) {
    }

    /**
     * 列表查询模型转换
     *
     * @param dto: 工作流任务节点DTO对象
     * @return WorkflowNode
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowTaskNode convertListQueryModel(WorkflowTaskNodeDTO dto) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNode(dto);
    }

    /**
     * 构建列表查询条件，默认按 sort 升序
     *
     * @param entity:       工作流任务节点
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void buildListQueryWrapper(WorkflowTaskNode entity, QueryWrapper<WorkflowTaskNode> queryWrapper) {
        queryWrapper.lambda().orderByAsc(WorkflowTaskNode::getSort);
    }

    /**
     * 列表显示模型转换
     *
     * @param list: 工作流任务节点列表
     * @return List<WorkflowNodeVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private List<WorkflowTaskNodeVO> convertNodeVoList(List<WorkflowTaskNode> list) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNodeVoList(list);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param voList: 工作流任务节点VO列表
     * @return List<WorkflowNodeVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private List<WorkflowTaskNodeVO> assignment(List<WorkflowTaskNodeVO> voList) {
        return voList;
    }

    /**
     * 工作流任务节点详情查询
     *
     * @param id: id
     * @return WorkflowNodeVO
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public WorkflowTaskNodeVO getById(Long id) {
        WorkflowTaskNode entity = workflowTaskNodeRepository.getById(id);
        return assignment(convertNodeVo(entity));
    }

    /**
     * 详情显示模型转换
     *
     * @param entity: 工作流任务节点
     * @return WorkflowNodeVO
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowTaskNodeVO convertNodeVo(WorkflowTaskNode entity) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNodeVo(entity);
    }

    /**
     * 单条,增强返回参数追加
     *
     * @param vo: 工作流任务节点VO
     * @return WorkflowNodeVO
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowTaskNodeVO assignment(WorkflowTaskNodeVO vo) {
        return vo;
    }

    /**
     * 新增工作流任务节点
     *
     * @param saveDTO 工作流任务节点新增对象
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
    public boolean save(WorkflowTaskNodeSaveDTO saveDTO) {
        saveCheck(saveDTO);
        WorkflowTaskNode entity = convertSaveModel(saveDTO);
        boolean result = workflowTaskNodeRepository.save(entity);
        if (result) {
            afterSave(entity);
        }
        return result;
    }

    /**
     * 保存检查：编辑锁校验、按模型回填节点信息、默认值兜底
     *
     * @param saveDTO: 工作流任务节点保存Dto
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void saveCheck(WorkflowTaskNodeSaveDTO saveDTO) {
        assertWorkflowNotEnabled(saveDTO.getWorkflowId());
        fillModelNodeInfo(saveDTO);
        checkConfig(saveDTO.getWorkflowId(), saveDTO.getNodeKey(), saveDTO.getNodeName(), saveDTO.getNodeType(), saveDTO.getSourceModelCode());
        if (saveDTO.getRunMode() == null) {
            saveDTO.setRunMode("SYNC");
        }
        if (saveDTO.getFailStrategy() == null) {
            saveDTO.setFailStrategy("CONTINUE");
        }
        if (saveDTO.getSort() == null) {
            saveDTO.setSort(0);
        }
        if (saveDTO.getStatus() == null) {
            saveDTO.setStatus(Boolean.TRUE);
        }
    }

    /**
     * 新增模型转换
     *
     * @param saveDTO: 工作流任务节点保存Dto
     * @return WorkflowNode
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowTaskNode convertSaveModel(WorkflowTaskNodeSaveDTO saveDTO) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNode(saveDTO);
    }

    /**
     * 新增后处理：失效节点列表缓存及工作流路由缓存
     *
     * @param entity: 工作流任务节点
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void afterSave(WorkflowTaskNode entity) {
        transactionCacheEvictionSupport.evictAfterCommit("保存工作流任务节点后失效列表与路由缓存", () -> {
            workflowTaskNodeRepository.clearListCache(entity.getWorkflowId());
            workflowRuntimeRouteService.clearAllRouteCache();
        });
    }

    /**
     * 修改工作流任务节点
     *
     * @param updateDTO 工作流任务节点修改对象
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
    public boolean updateById(WorkflowTaskNodeUpdateDTO updateDTO) {
        updateCheck(updateDTO);
        WorkflowTaskNode oldEntity = workflowTaskNodeRepository.getById(updateDTO.getId());
        WorkflowTaskNode entity = convertUpdateModel(updateDTO);
        LambdaUpdateWrapper<WorkflowTaskNode> updateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(entity, updateWrapper);
        boolean result = workflowTaskNodeRepository.update(entity, updateWrapper);
        if (result) {
            afterUpdate(entity, oldEntity);
        }
        return result;
    }

    /**
     * 更新检查：编辑锁校验、按模型回填节点信息
     *
     * @param updateDTO: 工作流任务节点更新对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void updateCheck(WorkflowTaskNodeUpdateDTO updateDTO) {
        ArgumentAssert.notNull(updateDTO.getId(), "id不能为空");
        assertWorkflowNotEnabled(updateDTO.getWorkflowId());
        fillModelNodeInfo(updateDTO);
        checkConfig(updateDTO.getWorkflowId(), updateDTO.getNodeKey(), updateDTO.getNodeName(), updateDTO.getNodeType(), updateDTO.getSourceModelCode());
    }

    /**
     * 修改模型转换
     *
     * @param updateDTO: 工作流任务节点更新对象
     * @return WorkflowNode
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowTaskNode convertUpdateModel(WorkflowTaskNodeUpdateDTO updateDTO) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNode(updateDTO);
    }

    /**
     * 构建修改条件
     *
     * @param entity:        工作流任务节点
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void buildUpdateWrapper(WorkflowTaskNode entity, LambdaUpdateWrapper<WorkflowTaskNode> updateWrapper) {
        updateWrapper.eq(WorkflowTaskNode::getId, entity.getId());
    }

    /**
     * 修改后处理：失效节点列表缓存及工作流路由缓存（覆盖新旧所属工作流）
     *
     * @param entity:    工作流任务节点
     * @param oldEntity: 修改前的工作流任务节点
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void afterUpdate(WorkflowTaskNode entity, WorkflowTaskNode oldEntity) {
        transactionCacheEvictionSupport.evictAfterCommit("更新工作流任务节点后失效列表与路由缓存", () -> {
            if (oldEntity != null) {
                workflowTaskNodeRepository.clearListCache(oldEntity.getWorkflowId());
            }
            workflowTaskNodeRepository.clearListCache(entity.getWorkflowId());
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
        WorkflowTaskNode entity = workflowTaskNodeRepository.getById(id);
        deleteCheck(entity);
        LockInfo lockInfo = acquireWorkflowNodeLock(entity.getWorkflowId());
        if (lockInfo == null) {
            throw new IllegalArgumentException("配置正在被其他操作处理，请稍后重试");
        }
        try {
            boolean result = workflowTaskNodeRepository.removeById(id);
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
     * @param entity: 工作流任务节点
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void deleteCheck(WorkflowTaskNode entity) {
        ArgumentAssert.notNull(entity, "配置不存在，无法删除");
        assertWorkflowNotEnabled(entity.getWorkflowId());
    }

    /**
     * 删除后处理：失效节点列表缓存及工作流路由缓存
     *
     * @param entity: 工作流任务节点
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void afterDelete(WorkflowTaskNode entity) {
        transactionCacheEvictionSupport.evictAfterCommit("删除工作流任务节点后失效列表与路由缓存", () -> {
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
     * 节点配置校验：校验工作流定义存在、节点编码/名称/类型/模型非空
     *
     * @param workflowId:      工作流ID
     * @param nodeKey:         节点编码
     * @param nodeName:        节点名称
     * @param nodeType:        节点类型
     * @param sourceModelCode: 源模型编码
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void checkConfig(Long workflowId, String nodeKey, String nodeName, String nodeType, String sourceModelCode) {
        ArgumentAssert.notNull(workflowId, "工作流ID不能为空");
        ArgumentAssert.notNull(workflowDefinitionRepository.getById(workflowId), "工作流定义不存在");
        ArgumentAssert.notEmpty(nodeKey, "节点编码不能为空");
        ArgumentAssert.notEmpty(nodeName, "节点名称不能为空");
        ArgumentAssert.notEmpty(nodeType, "节点类型不能为空");
        ArgumentAssert.isTrue(WorkflowNodeTypeEnum.contains(nodeType), "节点类型不合法");
        ArgumentAssert.notEmpty(sourceModelCode, "节点数据标准不能为空");
    }

    /**
     * 按模型回填保存对象的节点编码、名称、源模型名称
     *
     * @param saveDTO: 工作流任务节点保存Dto
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void fillModelNodeInfo(WorkflowTaskNodeSaveDTO saveDTO) {
        ArgumentAssert.notEmpty(saveDTO.getSourceModelCode(), "节点数据标准不能为空");
        Model apiModel = modelRepository.getByCode(null, saveDTO.getSourceModelCode());
        ArgumentAssert.notNull(apiModel, "节点数据标准不存在");
        saveDTO.setNodeKey(apiModel.getCode());
        saveDTO.setNodeName(StringUtils.defaultIfBlank(apiModel.getName(), apiModel.getCode()));
        saveDTO.setSourceModelName(apiModel.getName());
    }

    /**
     * 按模型回填更新对象的节点编码、名称、源模型名称
     *
     * @param updateDTO: 工作流任务节点更新对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void fillModelNodeInfo(WorkflowTaskNodeUpdateDTO updateDTO) {
        ArgumentAssert.notEmpty(updateDTO.getSourceModelCode(), "节点数据标准不能为空");
        Model apiModel = modelRepository.getByCode(null, updateDTO.getSourceModelCode());
        ArgumentAssert.notNull(apiModel, "节点数据标准不存在");
        updateDTO.setNodeKey(apiModel.getCode());
        updateDTO.setNodeName(StringUtils.defaultIfBlank(apiModel.getName(), apiModel.getCode()));
        updateDTO.setSourceModelName(apiModel.getName());
    }
}
