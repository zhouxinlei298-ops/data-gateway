package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.domain.repository.task.TransformTaskInstanceRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiData;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskInstance;
import org.apollo.data.gateway.infrastructure.framework.chain.RequestFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRequestData;
import org.apollo.data.gateway.infrastructure.framework.web.ServerWebDataExchange;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * description: 目标请求body映射请求过滤器
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Component
public class TransformTaskInstanceRequestFilter implements RequestFilter, Ordered {

    @Autowired
    private TransformTaskInstanceRepository transformTaskInstanceRepository;

    @Override
    public Object filter(ServerWebDataExchange exchange, RequestFilterChain chain) {
        List<TaskRequestData> targetRequestDataList = exchange.getAttribute(GatewayConstant.GATEWAY_TARGET_REQUEST_DATA_LIST);
        for (TaskRequestData taskRequestData : targetRequestDataList) {
            TransformTaskInstance transformTaskInstance = new TransformTaskInstance();
            TransformTask transformTask = taskRequestData.getTransformTask();
            transformTaskInstance.setTaskId(transformTask.getTaskId());
            ApiData apiData = taskRequestData.getApiData();
            String rpcType = apiData.getRpcType();
            transformTaskInstance.setProtocol(rpcType);
            transformTaskInstance.setRequestUrl(taskRequestData.getUrl());
            transformTaskInstance.setRequestFormat(apiData.getRequestFormat());
            transformTaskInstance.setRequestMethod(apiData.getRequestMethod());
        }
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return Integer.MIN_VALUE + 4;
    }
}
