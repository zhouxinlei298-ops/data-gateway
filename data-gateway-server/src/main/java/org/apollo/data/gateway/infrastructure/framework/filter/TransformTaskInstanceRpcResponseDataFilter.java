package org.apollo.data.gateway.infrastructure.framework.filter;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.MapUtils;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.BatchTaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskResponseData;
import org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.support.DataResponseException;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * description: 数据转换任务实例RPC响应写入请求过滤器
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Slf4j
@Component
public class TransformTaskInstanceRpcResponseDataFilter implements ApiFilter, Ordered {

    @Override
    public Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        return ApiFilterExecutionSupport.runBlocking(() -> {
            // 获取批量执行结果
            BatchTaskExecutionResult batchResult = exchange.getAttribute(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_ATTR);
            ArgumentAssert.notNull(batchResult, "批量执行结果为空");

            // 检查所有任务是否成功并收集数据
            Map<String, TaskExecutionResult> results = batchResult.getResults();
            if (MapUtils.isEmpty(results)) {
                throw new DataResponseException("批量执行结果中没有任务数据");
            }
            // 收集成功任务的数据，同时检查是否有失败任务
            List<TaskResponseData> dataList = results.values().stream()
                    .map(taskResult -> {
                        if (!taskResult.isSuccess()) {
                            // 遇到失败任务，立即抛出异常
                            throw new DataResponseException(taskResult.getErrorMessage());
                        }
                        // 成功任务且有数据，转换为响应数据
                        TaskResponseData responseData = new TaskResponseData();
                        responseData.setTaskId(taskResult.getTaskId());
                        responseData.setData(taskResult.getData());
                        return responseData;
                    })
                    .collect(Collectors.toList());

            // 将处理后的数据存入上下文
            exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_DATA_LIST, dataList);
        }).then(Mono.defer(() -> chain.filter(exchange)));
    }

    @Override
    public int getOrder() {
        return SortedApiEnum.TRANSFORM_TASK_INSTANCE_RPC_RESPONSE_DATA_FILTER.getOrder();
    }
}
