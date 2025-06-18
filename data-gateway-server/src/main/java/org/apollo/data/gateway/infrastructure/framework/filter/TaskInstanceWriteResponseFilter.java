package org.apollo.data.gateway.infrastructure.framework.filter;

import com.google.common.collect.Lists;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.infrastructure.framework.chain.RequestFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.BatchTaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskResponseData;
import org.apollo.data.gateway.infrastructure.framework.web.ServerWebDataExchange;
import org.apollo.data.gateway.infrastructure.support.DataGatewayResponseException;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * description: 数据转换任务实例响应写入请求过滤器
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Slf4j
@Component
public class TaskInstanceWriteResponseFilter implements RequestFilter, Ordered {

    @Override
    public Object filter(ServerWebDataExchange exchange, RequestFilterChain chain) {
        BatchTaskExecutionResult batchResult = exchange.getAttribute(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_ATTR);
        Map<String, TaskExecutionResult> batchResultResults = batchResult.getResults();
        boolean success = true;
        String errorMessage = null;
        List<TaskResponseData> dataList = Lists.newArrayList();
        for (Map.Entry<String, TaskExecutionResult> resultEntry : batchResultResults.entrySet()) {
            TaskExecutionResult taskExecutionResult = resultEntry.getValue();
            if (!taskExecutionResult.isSuccess()) {
                success = false;
                errorMessage = taskExecutionResult.getErrorMessage();
                break;
            } else if (ObjectUtils.isNotEmpty(taskExecutionResult.getData())) {
                TaskResponseData taskResponseData = new TaskResponseData();
                taskResponseData.setTaskId(taskExecutionResult.getTaskId());
                taskResponseData.setData(taskExecutionResult.getData());
                dataList.add(taskResponseData);
            }
        }
        if (!success) {
            throw new DataGatewayResponseException(errorMessage);
        }
        exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_DATA_LIST, dataList);
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return Integer.MIN_VALUE + 6;
    }
}
