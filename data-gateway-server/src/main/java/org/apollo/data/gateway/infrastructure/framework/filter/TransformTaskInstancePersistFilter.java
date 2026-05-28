package org.apollo.data.gateway.infrastructure.framework.filter;

import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.context.ReactorRequestContextHolder;
import org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum;
import org.apollo.data.gateway.infrastructure.framework.message.TaskRuntimeDataProducer;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

/**
 * 数据转换任务实例持久化过滤器
 * <p>
 * 从 TransformTaskInstanceRpcApiFilter 中拆分出的持久化职责，
 * 负责将 RPC 执行结果（任务实例、日志）持久化到 MongoDB。
 * <p>
 * 执行顺序：在 RPC 执行之后、响应处理之前
 *
 * @author zhouxinlei
 * @since 2026-04-17
 */
@Slf4j
@Component
public class TransformTaskInstancePersistFilter implements ApiFilter, Ordered {

    @Autowired
    private TaskRuntimeDataProducer taskRuntimeDataProducer;

    @Override
    public Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        return Mono.deferContextual(contextView -> {
            List<TransformTaskInstanceDocument> taskInstances = exchange.getAttribute(GatewayConstant.GATEWAY_CURRENT_TRANSFORM_TASK_INSTANCE_LIST);
            List<TransformTaskLogDocument> taskLogs = exchange.getAttribute(GatewayConstant.GATEWAY_CURRENT_TASK_LOG_LIST);
            Map<String, Object> localContextMap = ReactorRequestContextHolder.getContextMap(contextView);

            taskRuntimeDataProducer.sendAsync(taskInstances, taskLogs, localContextMap)
                    .subscribe(
                            unused -> {
                            },
                            e -> log.error("运行时数据消息发送失败，不影响响应返回", e));
            return chain.filter(exchange);
        });
    }

    @Override
    public int getOrder() {
        return SortedApiEnum.TRANSFORM_TASK_INSTANCE_PERSIST_FILTER.getOrder();
    }
}
