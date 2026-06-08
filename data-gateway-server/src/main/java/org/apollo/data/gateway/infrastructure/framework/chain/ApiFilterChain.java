package org.apollo.data.gateway.infrastructure.framework.chain;

import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import reactor.core.publisher.Mono;

/**
 * description: API过滤器链接口
 * <p>
 * 基于责任链模式定义过滤器链的执行协议。每个 {@link org.apollo.data.gateway.infrastructure.framework.filter.ApiFilter}
 * 在处理完自身逻辑后，通过调用过滤器链的 {@link #filter} 方法将请求传递给下一个过滤器，
 * 直到所有过滤器执行完毕或某个过滤器中断链路。
 * <p>
 * 整个链路以 Reactor {@link Mono} 组合执行，支持非阻塞的响应式处理。
 *
 * @author zhouxinlei
 * @since 2025-06-09 13:49:30
 */
public interface ApiFilterChain {

    /**
     * 执行过滤器链的下一个节点
     *
     * @param exchange 服务端API数据交换上下文，携带请求、响应和属性信息
     * @return Mono<Object> 过滤器链处理结果，链路结束时返回 Mono.empty()
     */
    Mono<Object> filter(ServerApiDataExchange exchange);

}
