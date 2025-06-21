package org.apollo.data.gateway.infrastructure.framework.executor;

import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRequestData;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;

import java.util.function.BiConsumer;

/**
 * description: 抽象数据转换执行器
 *
 * @author zhouxinlei
 * @since 2025-06-21 16:56:07
 */
public abstract class AbstractDataTransformExecutor implements DataTransformExecutor {

    protected void setRequestBody(TaskRequestData taskRequestData,
                                  BiConsumer<TaskRequestData, RequestBodyData> setter,
                                  Object body,
                                  SchemaFieldTypeEnum bodyType) {
        RequestBodyData requestBodyData = new RequestBodyData();
        requestBodyData.setBody(body);
        requestBodyData.setBodyType(bodyType);
        setter.accept(taskRequestData, requestBodyData);
    }

}
