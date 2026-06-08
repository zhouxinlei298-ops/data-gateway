package org.apollo.data.gateway.infrastructure.framework.handler;

import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import reactor.core.publisher.Mono;

/**
 * API数据处理器接口，定义了处理API请求的核心入口方法。
 * 作为ApiFilterChain的终端处理器，负责编排整个过滤器链的执行。
 *
 * @author zhouxinlei
 * @since 2025-06-09 14:01:25
 */
public interface ApiDataHandler {

    /**
     * 处理API请求，驱动过滤器链执行并返回处理结果。
     *
     * @param exchange 服务端API数据交换对象，封装了请求和响应的上下文信息
     * @return 响应式处理结果，包含目标应用返回的数据
     */
    Mono<Object> handle(ServerApiDataExchange exchange);

}
