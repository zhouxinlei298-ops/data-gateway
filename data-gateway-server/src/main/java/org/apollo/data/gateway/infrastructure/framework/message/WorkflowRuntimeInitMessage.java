package org.apollo.data.gateway.infrastructure.framework.message;

import lombok.Data;
import lombok.experimental.Accessors;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeContext;

import java.util.HashMap;
import java.util.Map;

/**
 * 工作流运行态持久化消息。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Data
@Accessors(chain = true)
public class WorkflowRuntimeInitMessage {

    private WorkflowRuntimeContext runtimeContext;
    private WorkflowNodeInstanceDocument currentNodeInstance;
    private Map<String, Object> localContextMap = new HashMap<>();
}
