package org.apollo.data.gateway.infrastructure.framework.entity;

import lombok.Data;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;

import java.io.Serial;
import java.io.Serializable;

/**
 * description: 任务响应数据
 *
 * @author zhouxinlei
 * @since 2025-06-06 13:44:59
 */
@Data
public class TaskResponseData implements Serializable {

    @Serial
    private static final long serialVersionUID = 8667736025683757785L;
    private String taskId;

    private Object data;

}
