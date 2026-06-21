package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import reactor.core.publisher.Mono;

/**
 * API过滤器核心接口，是 {@code /openapi/**} 请求处理管线的基础抽象。
 * <p>
 * 每个过滤器负责对 {@link ServerApiDataExchange} 执行特定的处理逻辑（如IP校验、应用验证、
 * 数据解密、数据映射等），处理完成后通过 {@link ApiFilterChain} 将请求传递给下一个过滤器。
 * 过滤器的执行顺序由 {@link org.springframework.core.Ordered} 控制或通过注册顺序确定。
 * <p>
 * 所有过滤器方法必须返回 {@link reactor.core.publisher.Mono}，禁止在热点链路中调用 {@code .block()}。
 * 同步阻塞操作应通过 {@link ApiFilterExecutionSupport#callBlocking} 或
 * {@link ApiFilterExecutionSupport#runBlocking} 切换到 {@code boundedElastic} 线程池执行。
 *
 * @author zhouxinlei
 * @see ApiFilterChain
 * @see ServerApiDataExchange
 * @see ApiFilterExecutionSupport
 * @since 2025-06-09 13:48:43
 */
public interface ApiFilter {

    /**
     * 执行过滤器逻辑，处理请求并将结果传递给下一个过滤器。
     * <p>
     * 实现类应在此方法中完成自身职责（如参数校验、数据解密、字段映射等），
     * 然后调用 {@code chain.filter(exchange)} 继续执行后续过滤器。
     * 若需中断链路，可直接返回包含错误信息的 {@code Mono.error(...)}。
     *
     * @param exchange 服务端API数据交换对象，包含请求参数、响应体和属性上下文
     * @param chain    过滤器链，用于将请求传递给下一个过滤器
     * @return {@code Mono<Object>} 处理结果，通常为链路末端过滤器的返回值或错误信号
     */
    Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain);

}
