package org.apollo.data.gateway.infrastructure.framework.executor;

import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.entity.*;
import org.apollo.data.gateway.infrastructure.framework.enums.DataTransformEnum;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.gateway.common.entity.ResponseFieldData;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * description: 请求数据转换执行器
 *
 * @author zhouxinlei
 * @since 2025-06-12 15:54:53
 */
@Component
public class DataTransformDefaultExecutor extends AbstractDataTransformExecutor {

    @Override
    public TaskRequest transformRequest(ServerApiDataExchange exchange, ApplicationAPIData applicationApiData, TransformTask transformTask) {
        // 构建基础请求数据
        TaskRequest taskRequestData = buildBaseTaskRequestData(exchange, transformTask);
        // 设置请求体的不同格式
        setupRequestBodyFormats(taskRequestData, exchange, transformTask);
        return taskRequestData;
    }

    @Override
    public Object transformResponse(ServerApiDataExchange exchange, TaskResponseData taskResponseData, List<ResponseFieldData> responseSchemaFields) {
        if (ObjectUtils.isEmpty(taskResponseData) || ObjectUtils.isEmpty(taskResponseData.getData())) {
            return null;
        }
        return taskResponseData.getData();
    }

    @Override
    public String named() {
        return DataTransformEnum.DEFAULT_NO_TRANSFORM.getCode();
    }
}
