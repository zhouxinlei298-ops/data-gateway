package org.apollo.data.gateway.infrastructure.framework.executor;

import org.apollo.data.gateway.domain.model.RequestData;
import org.apollo.data.gateway.domain.model.TaskRequestData;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.enums.DataTransformEnum;
import org.apollo.data.gateway.infrastructure.framework.web.ServerWebDataExchange;
import org.springframework.stereotype.Component;

/**
 * description: 请求数据转换执行器
 *
 * @author zhouxinlei
 * @since 2025-06-12 15:54:53
 */
@Component
public class DataTransformResponseExecutor implements DataTransformExecutor {

    @Override
    public TaskRequestData transform(ServerWebDataExchange exchange, ApplicationAPIData applicationApiData, TransformTask transformTask) {
        return null;
    }

    @Override
    public String named() {
        return DataTransformEnum.RESPONSE_TRANSFORM.getCode();
    }
}
