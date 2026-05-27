package org.apollo.data.gateway.infrastructure.framework.filter;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.BatchTaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRequest;
import org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum;
import org.apollo.data.gateway.infrastructure.framework.service.BatchTaskExecutionService;
import org.apollo.data.gateway.infrastructure.framework.service.TransformTaskDailyStatsAsyncService;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.core.util.NetworkUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * description: 数据转换任务实例RPC请求过滤器
 * 薄编排器 — 委托 BatchTaskExecutionService 执行并行 RPC 调用
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Slf4j
@Component
public class TransformTaskInstanceRpcApiFilter implements ApiFilter, Ordered {

    @Autowired
    private BatchTaskExecutionService batchTaskExecutionService;
    @Autowired
    private TransformTaskDailyStatsAsyncService dailyStatsAsyncService;

    @Override
    public Object filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        String clientIp = NetworkUtil.getIpAddress(exchange.getRequest());
        List<TransformTaskInstanceDocument> taskInstances = exchange.getAttribute(
                GatewayConstant.GATEWAY_CURRENT_TRANSFORM_TASK_INSTANCE_LIST);
        ArgumentAssert.notEmpty(taskInstances, "任务实例不能为空");

        // 响应式执行 → 同步边界（Filter 链是同步的，此处 .block() 在 Servlet 线程上安全）
        BatchTaskExecutionResult batchResult = batchTaskExecutionService
                .executeBatch(taskInstances, clientIp)
                .block();
        Objects.requireNonNull(batchResult,"批量任务执行服务结果为空");
        exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_ATTR, batchResult);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_TASK_LOG_LIST,
                batchResult.getTaskLogs());

        // 异步写入每日统计
        String tenantId = RequestLocalContextHolder.getTenantId();
        List<TaskRequest> taskRequests = exchange.getAttribute(
                GatewayConstant.GATEWAY_TARGET_REQUEST_DATA_LIST);
        dailyStatsAsyncService.recordStatsAsync(tenantId, taskRequests, batchResult);

        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return SortedApiEnum.TRANSFORM_TASK_INSTANCE_RPC_FILTER.getOrder();
    }
}
