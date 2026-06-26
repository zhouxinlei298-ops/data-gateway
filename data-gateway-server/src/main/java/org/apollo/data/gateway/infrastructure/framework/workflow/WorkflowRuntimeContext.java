package org.apollo.data.gateway.infrastructure.framework.workflow;

import lombok.Data;
import lombok.experimental.Accessors;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;

import java.io.Serializable;
import java.util.Map;

/**
 * 当前请求命中的工作流运行时上下文。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Data
@Accessors(chain = true)
public class WorkflowRuntimeContext implements Serializable {

    private static final long serialVersionUID = -8624571700014294909L;

    /**
     * 本次请求关联的工作流实例ID；新建实例时由解析阶段生成，已有实例时来自 Mongo 查询结果。
     */
    private String workflowInstanceId;

    /**
     * 本次请求所属租户。工作流定义与路由是全局配置，运行态实例、节点、记录按租户隔离。
     */
    private String tenantId;

    /**
     * 解析阶段判断是否倾向于创建新实例。消费端仍以 Mongo 实际存在性为准，避免重推或并发场景误判。
     */
    private boolean newInstance;

    /**
     * START 首次触发时占用的 Redis 幂等 key；由 ApiFilter 链路最终释放。
     */
    private String idempotentRedisKey;

    /**
     * 当前请求是否拿到 Redis 幂等锁，仅表示短期锁持有状态，不代表 Mongo 实例一定已创建。
     */
    private boolean lockHolder;

    /**
     * 命中的工作流定义，包含 workflowKey、version、业务类型、编排开关等定义级配置。
     */
    private WorkflowDefinition workflowDefinition;

    /**
     * 工作流级触发规则，定义入口模型、业务标识表达式和业务名称表达式。
     */
    private WorkflowTrigger workflowTrigger;

    /**
     * 工作流入口节点，即触发规则绑定的 START 节点。它在同一个工作流实例内保持不变。
     */
    private WorkflowTaskNode triggerNode;

    /**
     * 本次 /openapi/V2/pushData 请求实际命中的节点。首次触发时通常等于 triggerNode；
     * 后续节点或重推场景下表示当前要执行/更新的节点。
     */
    private WorkflowTaskNode currentNode;

    /**
     * 已存在的工作流实例文档；新建实例首次触发时可能为空。
     */
    private WorkflowInstanceDocument workflowInstance;

    /**
     * currentNode 对应的运行态节点实例；实例尚未初始化或历史兼容场景下可能为空。
     */
    private WorkflowNodeInstanceDocument currentNodeInstance;

    /**
     * 本次请求是否命中入口模型。该字段只描述请求来源，不等价于“新建实例”；
     * START 节点重推时也可能为 true。
     */
    private boolean startNodeRequest;

    /**
     * 是否命中短期幂等或重复触发语义。重推链路不应仅凭该字段跳过运行态消息发送。
     */
    private boolean duplicate;

    /**
     * 路由决策结果，用于前端/调用方理解为什么短路或如何命中工作流。
     */
    private WorkflowRouteDecision routeDecision;

    /**
     * 业务标识编码，例如 projectCode。
     */
    private String businessKeyCode;

    /**
     * 业务标识名称，例如“项目编码”。
     */
    private String businessKeyName;

    /**
     * 业务标识值，例如具体项目编码 P001。
     */
    private String businessKeyValue;

    /**
     * 业务对象名称，用于列表展示和人工识别，例如项目名称。
     */
    private String businessObjectName;

    /**
     * 工作流实例上下文数据；新建实例时从请求提取，已有实例时优先沿用实例固化的上下文。
     */
    private Map<String, Object> contextData;

    /**
     * 本次请求的 Schema 后请求体；用于 Repeatable 节点从当前推送数据提取记录标识。
     */
    private Map<String, Object> currentRequestData;
}
