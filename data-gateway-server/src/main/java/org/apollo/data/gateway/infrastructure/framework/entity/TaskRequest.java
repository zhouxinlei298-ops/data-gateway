package org.apollo.data.gateway.infrastructure.framework.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;
import org.apollo.gateway.common.entity.ApiData;
import org.apollo.gateway.common.entity.ApplicationData;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;

import java.io.Serializable;

/**
 * description: 任务请求数据
 *
 * @author zhouxinlei
 * @since 2025-06-06 13:44:59
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TaskRequest extends Request implements Serializable {

    private static final long serialVersionUID = 7475921707841348529L;
    private TransformTask transformTask;

    private ApplicationData targetApplicationData;

    private ApiData targetApiData;

    private RequestBodyData originalDecryptBody;

    private RequestBodyData originalBody;

    private RequestBodyData encryptBody;

}
