package org.apollo.data.gateway.infrastructure.framework.message;

import lombok.Data;
import lombok.experimental.Accessors;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeContext;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 转换任务运行数据消息载体
 * <p>
 * 封装需要通过 RabbitMQ 异步传递的任务实例、任务日志和请求上下文信息，
 * 由 {@link TaskRuntimeDataProducer} 发送、{@link TaskRuntimeDataConsumer} 消费。
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-10
 */
@Data
@Accessors(chain = true)
public class TaskRuntimeDataMessage {

    /**
     * 转换任务实例文档列表
     */
    private List<TransformTaskInstanceDocument> taskInstances;

    /**
     * 转换任务日志文档列表
     */
    private List<TransformTaskLogDocument> taskLogs;

    /**
     * 请求上下文信息（包含租户ID等），用于在消费端恢复上下文
     */
    private Map<String, Object> localContextMap = new HashMap<>();

    /**
     * 工作流运行期上下文；非工作流请求为 null，消费端据此决定是否执行工作流持久化。
     */
    private WorkflowRuntimeContext runtimeContext;

    /**
     * 本次命中的工作流当前节点实例；由同步链路构建，消费端据此 upsert 节点实例与记录。
     */
    private WorkflowNodeInstanceDocument currentNodeInstance;
}
