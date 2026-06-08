package org.apollo.data.gateway.infrastructure.framework.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;
import org.apollo.gateway.common.entity.ApiData;
import org.apollo.gateway.common.entity.ApplicationData;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.enums.TaskBodyRoleEnum;

import java.io.Serial;
import java.io.Serializable;
import java.util.EnumMap;
import java.util.Map;

/**
 * description: 任务RPC请求数据
 *
 * @author zhouxinlei
 * @since 2025-06-06 13:44:59
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TaskRpcRequest extends RpcRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 7475921707841348529L;

    private final Map<TaskBodyRoleEnum, RequestBodyData> bodies = new EnumMap<>(TaskBodyRoleEnum.class);

    private TransformTask transformTask;

    private ApplicationData targetApplicationData;

    private ApiData targetApiData;

    public RequestBodyData getBody(TaskBodyRoleEnum role) {
        return bodies.get(role);
    }

    public void setBody(TaskBodyRoleEnum role, RequestBodyData bodyData) {
        if (role == TaskBodyRoleEnum.BODY) {
            super.setBody(bodyData);
        }
        bodies.put(role, bodyData);
    }

    public RequestBodyData getEffectiveBody() {
        RequestBodyData reEncryptBody = getBody(TaskBodyRoleEnum.RE_ENCRYPT);
        if (reEncryptBody != null && reEncryptBody.getBody() != null) {
            return reEncryptBody;
        }
        return getBody();
    }

    @Override
    public RequestBodyData getBody() {
        RequestBodyData body = bodies.get(TaskBodyRoleEnum.BODY);
        return body != null ? body : super.getBody();
    }

    @Override
    public void setBody(RequestBodyData body) {
        setBody(TaskBodyRoleEnum.BODY, body);
    }

}
