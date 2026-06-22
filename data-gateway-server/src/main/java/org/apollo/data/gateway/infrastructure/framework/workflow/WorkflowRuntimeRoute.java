package org.apollo.data.gateway.infrastructure.framework.workflow;

import lombok.Data;
import lombok.experimental.Accessors;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowContextField;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 工作流运行期定义路由。
 *
 * @author zhouxinlei
 * @since 2026-06-21
 */
@Data
@Accessors(chain = true)
public class WorkflowRuntimeRoute implements Serializable {

    private static final long serialVersionUID = -6426610600572729056L;

    private boolean matched;
    private WorkflowDefinition workflowDefinition;
    private WorkflowTrigger workflowTrigger;
    private Map<String, WorkflowTaskNode> nodesBySourceModelCode;
    private Map<String, WorkflowTaskNode> nodesByNodeKey;
    private List<WorkflowContextField> contextFields;

    public static WorkflowRuntimeRoute empty() {
        return new WorkflowRuntimeRoute().setMatched(false);
    }
}
