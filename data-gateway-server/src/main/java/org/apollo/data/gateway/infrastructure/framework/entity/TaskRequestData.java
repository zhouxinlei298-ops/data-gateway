package org.apollo.data.gateway.infrastructure.framework.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;

import java.io.Serializable;

/**
 * description: 请求数据
 *
 * @author zhouxinlei
 * @since 2025-06-06 13:44:59
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TaskRequestData extends RequestData implements Serializable {

    private static final long serialVersionUID = -7936107492405797545L;
    private TransformTask transformTask;

    private RequestBodyData originalDecryptBody;

    private RequestBodyData originalBody;

    private RequestBodyData encryptBody;

}
