package org.apollo.data.gateway.infrastructure.framework.workflow;

import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 工作流运行期模型路由。
 *
 * @author zhouxinlei
 * @since 2026-06-21
 */
@Data
@Accessors(chain = true)
public class WorkflowRuntimeModelRoute implements Serializable {

    private static final long serialVersionUID = -3404691889749486200L;

    private boolean matched;
    private Long workflowId;
    private String nodeKey;
    private String nodeType;
    private String sourceModelCode;

    public static WorkflowRuntimeModelRoute empty() {
        return new WorkflowRuntimeModelRoute().setMatched(false);
    }
}
