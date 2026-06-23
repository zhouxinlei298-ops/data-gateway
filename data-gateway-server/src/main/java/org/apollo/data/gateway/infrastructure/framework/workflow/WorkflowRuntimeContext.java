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

    private String workflowInstanceId;
    private boolean newInstance;
    private String idempotentRedisKey;
    private boolean lockHolder;
    private WorkflowDefinition workflowDefinition;
    private WorkflowTrigger workflowTrigger;
    private WorkflowTaskNode triggerNode;
    private WorkflowTaskNode currentNode;
    private WorkflowInstanceDocument workflowInstance;
    private WorkflowNodeInstanceDocument currentNodeInstance;
    private boolean startNodeRequest;
    private boolean duplicate;
    private WorkflowRouteDecision routeDecision;
    private String businessKeyCode;
    private String businessKeyName;
    private String businessKeyValue;
    private String businessObjectName;
    private Map<String, Object> contextData;
}
