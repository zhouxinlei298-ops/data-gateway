package org.apollo.data.gateway.domain.service.workflow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.lock.annotation.DistributedLock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowConfigValidateVO;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowEdgeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTaskNodeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTriggerRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowEdge;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockFailureStrategy;
import org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys;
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
 * 工作流启用/禁用领域服务。
 *
 * <p>启用与禁用统一收敛到本独立 Bean，避免在 {@code WorkflowDefinitionServiceImpl}
 * 内自调用导致 {@link DistributedLock} 切面失效；锁键为 {@code workflow:{workflowKey}}
 * （全局键，不带租户），覆盖同 workflowKey 的并发启停操作。</p>
 *
 * <p>{@link #validate(Long)} 为只读校验，不写库、不清缓存；
 * {@link #enable(String, Long)} 在同一事务内停用旧版本并启用目标版本，
 * 路由预热为 best-effort：预热失败降级为 warning，不回滚、不判校验失败。</p>
 *
 * @author zhouxinlei
 * @since 2026-12-19
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowActivationService {

    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final WorkflowTaskNodeRepository workflowTaskNodeRepository;
    private final WorkflowTriggerRepository workflowTriggerRepository;
    private final WorkflowEdgeRepository workflowEdgeRepository;
    private final WorkflowRuntimeRouteService workflowRuntimeRouteService;

    /**
     * 工作流配置只读校验：校验定义、节点、触发规则、连线及源模型路由配置。
     * 不修改任何数据、不清缓存、不预热路由。
     *
     * @param workflowId 工作流ID
     * @return WorkflowConfigValidateVO 校验结果
     * @author zhouxinlei
     * @since 2026-12-19
     */
    public WorkflowConfigValidateVO validate(Long workflowId) {
        ArgumentAssert.notNull(workflowId, "工作流ID不能为空");
        WorkflowConfigValidateVO result = new WorkflowConfigValidateVO();
        WorkflowDefinition definition = workflowDefinitionRepository.getById(workflowId);
        if (definition == null) {
            return result.addError("工作流定义不存在")
                    .setPassed(Boolean.FALSE)
                    .setSummary("工作流配置校验未通过");
        }

        validateDefinition(definition, result);
        List<WorkflowTaskNode> nodes = workflowTaskNodeRepository.listByWorkflowId(workflowId);
        List<WorkflowTrigger> triggers = workflowTriggerRepository.list(new LambdaQueryWrapper<WorkflowTrigger>()
                .eq(WorkflowTrigger::getWorkflowId, workflowId));
        List<WorkflowEdge> edges = workflowEdgeRepository.listByWorkflowId(workflowId);

        Map<String, WorkflowTaskNode> nodeMap = nodes.stream()
                .filter(node -> StringUtils.isNotBlank(node.getNodeKey()))
                .collect(Collectors.toMap(WorkflowTaskNode::getNodeKey, Function.identity(), (left, right) -> left));

        validateNodes(nodes, result);
        validateSourceModelRouteUnique(nodes, result);
        validateTriggers(triggers, nodeMap, result);
        validateEdges(definition, edges, nodeMap, result);

        boolean passed = result.getErrors().isEmpty();
        result.setPassed(passed);
        result.setSummary(passed ? "工作流配置校验通过" : "工作流配置校验未通过");
        return result;
    }

    /**
     * 启用工作流定义：校验通过后，在同一事务内停用同 workflowKey 其他已启用版本并启用目标版本，
     * 再清空并预热运行期路由缓存。预热失败降级为 warning，不回滚、不影响校验结果。
     *
     * @param workflowKey 工作流唯一标识（锁键来源）
     * @param workflowId  工作流ID
     * @return WorkflowConfigValidateVO 启用结果
     * @author zhouxinlei
     * @since 2026-12-19
     */
    @DistributedLock(
            name = "workflow-enable",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).workflowKey(#workflowKey)",
            expire = 60_000,
            acquireTimeout = 3_000,
            failureStrategy = ManagementLockFailureStrategy.class
    )
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public WorkflowConfigValidateVO enable(String workflowKey, Long workflowId) {
        WorkflowConfigValidateVO result = validate(workflowId);
        if (!Boolean.TRUE.equals(result.getPassed())) {
            return result;
        }
        WorkflowDefinition definition = workflowDefinitionRepository.getById(workflowId);
        if (definition == null) {
            return result.addError("工作流定义不存在")
                    .setPassed(Boolean.FALSE)
                    .setSummary("工作流配置校验未通过");
        }
        if (!Boolean.TRUE.equals(definition.getStatus())) {
            // 启用新版本前，停用同 workflowKey 的其他已启用版本
            deactivateOtherVersions(workflowKey, definition);
            definition.setStatus(Boolean.TRUE);
            workflowDefinitionRepository.updateById(definition);
            log.info("启用工作流定义成功，workflowKey={}, version={}, workflowId={}",
                    definition.getWorkflowKey(), definition.getVersion(), workflowId);
        }
        workflowRuntimeRouteService.clearAllRouteCache();
        try {
            workflowRuntimeRouteService.warmUpWorkflowRoute(workflowId);
        } catch (Exception e) {
            // 预热为 best-effort：失败仅记 warning，不回滚事务、不影响校验结果
            log.error("工作流启用后预热运行期路由失败，已降级为警告，workflowId={}", workflowId, e);
            result.addWarning("工作流运行期路由预热失败：" + e.getMessage());
        }
        result.setPassed(Boolean.TRUE)
                .setSummary("工作流配置校验通过并已启用");
        return result;
    }

    /**
     * 禁用工作流定义：已禁用时幂等成功；禁用成功后清空运行期路由缓存。
     *
     * @param workflowKey 工作流唯一标识（锁键来源）
     * @param workflowId  工作流ID
     * @return WorkflowConfigValidateVO 禁用结果
     * @author zhouxinlei
     * @since 2026-12-19
     */
    @DistributedLock(
            name = "workflow-disable",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).workflowKey(#workflowKey)",
            expire = 60_000,
            acquireTimeout = 3_000,
            failureStrategy = ManagementLockFailureStrategy.class
    )
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public WorkflowConfigValidateVO disable(String workflowKey, Long workflowId) {
        WorkflowDefinition definition = workflowDefinitionRepository.getById(workflowId);
        ArgumentAssert.notNull(definition, "工作流定义不存在");
        WorkflowConfigValidateVO result = new WorkflowConfigValidateVO()
                .setPassed(Boolean.TRUE)
                .setSummary("工作流已禁用");
        if (!Boolean.TRUE.equals(definition.getStatus())) {
            // 已禁用：幂等成功，仅清缓存
            workflowRuntimeRouteService.clearAllRouteCache();
            return result;
        }
        WorkflowDefinition updateEntity = new WorkflowDefinition()
                .setId(workflowId)
                .setStatus(Boolean.FALSE);
        boolean updated = workflowDefinitionRepository.updateById(updateEntity);
        if (updated) {
            workflowRuntimeRouteService.clearAllRouteCache();
            log.info("禁用工作流定义成功，workflowKey={}, version={}, workflowId={}",
                    definition.getWorkflowKey(), definition.getVersion(), workflowId);
        } else {
            result.setPassed(Boolean.FALSE)
                    .setSummary("工作流禁用失败")
                    .addError("工作流状态更新失败");
        }
        return result;
    }

    /**
     * 启用新版本前停用同 workflowKey 的其他已启用版本
     *
     * @param workflowKey:      工作流唯一标识
     * @param activeDefinition: 待启用的工作流定义
     * @author zhouxinlei
     * @since 2026-12-19
     */
    private void deactivateOtherVersions(String workflowKey, WorkflowDefinition activeDefinition) {
        List<WorkflowDefinition> sameKeyDefinitions = workflowDefinitionRepository.list(
                new LambdaQueryWrapper<WorkflowDefinition>()
                        .eq(WorkflowDefinition::getWorkflowKey, workflowKey)
                        .eq(WorkflowDefinition::getStatus, Boolean.TRUE)
                        .ne(WorkflowDefinition::getId, activeDefinition.getId()));
        if (sameKeyDefinitions.isEmpty()) {
            return;
        }
        sameKeyDefinitions.forEach(old -> old.setStatus(Boolean.FALSE));
        workflowDefinitionRepository.updateBatchById(sameKeyDefinitions);
        sameKeyDefinitions.forEach(old -> log.info("停用旧版本工作流，workflowKey={}, oldVersion={}, newVersion={}",
                old.getWorkflowKey(), old.getVersion(), activeDefinition.getVersion()));
    }

    /**
     * 校验工作流定义基础字段：workflowKey/workflowName/bizType 非空
     *
     * @param definition: 工作流定义
     * @param result:     校验结果
     * @author zhouxinlei
     * @since 2026-12-19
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
     * @since 2026-12-19
     */
    private void validateNodes(List<WorkflowTaskNode> nodes, WorkflowConfigValidateVO result) {
        if (nodes.isEmpty()) {
            result.addError("至少需要配置一个启用的节点定义");
            return;
        }
        Set<String> duplicateNodeKeys = findDuplicateKeys(nodes.stream()
                .map(WorkflowTaskNode::getNodeKey)
                .filter(StringUtils::isNotBlank)
                .toList());
        if (!duplicateNodeKeys.isEmpty()) {
            result.addError("节点编码重复：" + String.join("、", duplicateNodeKeys));
        }
        Set<String> nodeTypes = nodes.stream()
                .map(WorkflowTaskNode::getNodeType)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toSet());
        if (!nodeTypes.contains(WorkflowNodeTypeEnum.START.getCode())) {
            result.addError("节点定义必须包含开始节点");
        }
        if (!nodeTypes.contains(WorkflowNodeTypeEnum.TASK.getCode())) {
            result.addError("节点定义必须包含任务节点");
        }
        if (!nodeTypes.contains(WorkflowNodeTypeEnum.END.getCode())) {
            result.addError("节点定义必须包含结束节点");
        }
        nodes.forEach(node -> {
            String nodeName = StringUtils.defaultIfBlank(node.getNodeName(), node.getNodeKey());
            if (StringUtils.isBlank(node.getNodeKey())) {
                result.addError("存在节点编码为空的节点");
            }
            if (StringUtils.isBlank(node.getNodeType())) {
                result.addError(nodeName + " 的节点类型不能为空");
            } else if (!WorkflowNodeTypeEnum.contains(node.getNodeType())) {
                result.addError(nodeName + " 的节点类型不合法：" + node.getNodeType());
            }
            if (StringUtils.isBlank(node.getSourceModelCode())) {
                result.addError(nodeName + " 未选择模型");
            }
        });
    }

    /**
     * 校验触发规则列表：必须有且仅有一条、必须启用，并委托 {@link #validateTrigger} 校验单条规则
     *
     * @param triggers: 触发规则列表
     * @param nodeMap:  节点编码映射
     * @param result:   校验结果
     * @author zhouxinlei
     * @since 2026-12-19
     */
    private void validateTriggers(List<WorkflowTrigger> triggers,
                                  Map<String, WorkflowTaskNode> nodeMap,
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
        validateTrigger(trigger, nodeMap, result);
    }

    /**
     * 校验单条触发规则：触发类型/节点非空、触发节点为开始节点、开始模型一致、业务标识配置完整
     *
     * @param trigger: 触发规则
     * @param nodeMap: 节点编码映射
     * @param result:  校验结果
     * @author zhouxinlei
     * @since 2026-12-19
     */
    private void validateTrigger(WorkflowTrigger trigger,
                                 Map<String, WorkflowTaskNode> nodeMap,
                                 WorkflowConfigValidateVO result) {
        if (StringUtils.isBlank(trigger.getTriggerType())) {
            result.addError("触发类型不能为空");
        }
        if (StringUtils.isBlank(trigger.getTriggerNodeKey())) {
            result.addError("触发节点不能为空");
            return;
        }
        WorkflowTaskNode triggerNode = nodeMap.get(trigger.getTriggerNodeKey());
        if (triggerNode == null) {
            result.addError("触发节点不存在或未启用：" + trigger.getTriggerNodeKey());
        } else if (!WorkflowNodeTypeEnum.START.getCode().equals(triggerNode.getNodeType())) {
            result.addError("触发节点必须是开始节点：" + trigger.getTriggerNodeKey());
        } else if (!Objects.equals(trigger.getStartModelCode(), triggerNode.getSourceModelCode())) {
            result.addError("触发规则开始节点模型与开始节点模型不一致");
        }
        if (StringUtils.isBlank(trigger.getBusinessKeyCode())) {
            result.addError("触发规则业务标识编码不能为空");
        }
        if (StringUtils.isBlank(trigger.getBusinessKeyName())) {
            result.addError("触发规则业务标识名称不能为空");
        }
        if (StringUtils.isBlank(trigger.getBusinessKeyExpr())) {
            result.addError("触发规则业务标识取值表达式不能为空");
        }
    }

    /**
     * 校验源模型路由配置：工作流内节点模型不重复（同一工作流内不允许两个节点绑定相同模型），允许多个工作流复用同一模型
     *
     * @param nodes:  节点列表
     * @param result: 校验结果
     * @author zhouxinlei
     * @since 2026-12-19
     */
    private void validateSourceModelRouteUnique(List<WorkflowTaskNode> nodes, WorkflowConfigValidateVO result) {
        List<String> sourceModelCodes = nodes.stream()
                .map(WorkflowTaskNode::getSourceModelCode)
                .filter(StringUtils::isNotBlank)
                .toList();
        Set<String> duplicateSourceModels = findDuplicateKeys(sourceModelCodes);
        if (!duplicateSourceModels.isEmpty()) {
            result.addError("同一工作流内节点模型重复：" + String.join("、", duplicateSourceModels));
        }
        if (sourceModelCodes.isEmpty()) {
            return;
        }
        // 允许同一 modelCode 被多个启用工作流使用（多路由匹配），
        // 运行期 WorkflowRuntimeResolveService 会按业务标识匹配到正确的工作流。
    }

    /**
     * 校验连线：起止节点存在且不指向自身、连线无环、START 可达所有非开始节点且可达结束节点
     *
     * @param definition: 工作流定义
     * @param edges:      连线列表
     * @param nodeMap:    节点编码映射
     * @param result:     校验结果
     * @author zhouxinlei
     * @since 2026-12-19
     */
    private void validateEdges(WorkflowDefinition definition,
                               List<WorkflowEdge> edges,
                               Map<String, WorkflowTaskNode> nodeMap,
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
                .filter(node -> WorkflowNodeTypeEnum.START.getCode().equals(node.getNodeType()))
                .map(WorkflowTaskNode::getNodeKey)
                .findFirst()
                .orElse(null);
        if (startNodeKey != null) {
            Set<String> reachable = reachableNodes(startNodeKey, adjacency);
            nodeMap.values().stream()
                    .filter(node -> !WorkflowNodeTypeEnum.START.getCode().equals(node.getNodeType()))
                    .filter(node -> !reachable.contains(node.getNodeKey()))
                    .forEach(node -> result.addError("节点 " + node.getNodeKey() + " 无法从开始节点到达"));
            // END 可达性校验
            boolean endReachable = nodeMap.values().stream()
                    .filter(node -> WorkflowNodeTypeEnum.END.getCode().equals(node.getNodeType()))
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
     * @since 2026-12-19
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
     * @since 2026-12-19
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
     * @since 2026-12-19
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
     * @since 2026-12-19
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