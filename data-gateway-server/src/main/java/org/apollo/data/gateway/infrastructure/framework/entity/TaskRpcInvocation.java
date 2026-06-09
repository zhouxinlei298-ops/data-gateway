package org.apollo.data.gateway.infrastructure.framework.entity;

import lombok.Data;
import lombok.experimental.Accessors;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.gateway.common.entity.ApiData;
import org.apollo.gateway.common.entity.ApplicationData;

import java.io.Serial;
import java.io.Serializable;

/**
 * description: 单个转换任务的 RPC 调用上下文，聚合任务元数据和实际 RPC 请求。
 *
 * @author zhouxinlei
 * @since 2026-06-09
 */
@Data
@Accessors(chain = true)
public class TaskRpcInvocation implements Serializable {

    @Serial
    private static final long serialVersionUID = 3827708020185186782L;

    private TransformTask transformTask;

    private ApplicationData targetApplicationData;

    private ApiData targetApiData;

    private TaskRpcRequest rpcRequest;
}
