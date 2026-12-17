package org.apollo.data.gateway.infrastructure.framework.datasource;

import org.apollo.data.gateway.infrastructure.framework.datasource.mapping.HttpStatement;
import org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.Collections;
import java.util.Map;

/**
 * description: RPC请求执行器接口，定义远程过程调用的统一执行契约。
 * <p>
 * 所有RPC协议（如HTTP、gRPC等）的执行器均实现此接口，通过 {@link org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum}
 * 区分不同协议类型。支持Map参数和通用Object请求体两种调用方式，并提供将原始响应体自动解析为
 * {@link RpcResponse} 的便捷方法。
 *
 * @author zhouxinlei
 * @since 2025-06-16 15:05:53
 */
public interface RpcExecutor {

    /**
     * 使用Map参数执行RPC请求。
     *
     * @param appName       目标应用名称
     * @param httpStatement 请求映射信息，包含URI、HTTP方法等
     * @param headerMap     自定义请求头键值对
     * @param paramMap      请求参数键值对
     * @return 响应体字符串的Mono
     */
    Mono<String> exec(String appName, HttpStatement httpStatement, Map<String, String> headerMap, Map<String, Object> paramMap);

    /**
     * 使用通用Object请求体执行RPC请求。
     * <p>
     * 默认实现会将Map类型的payload委托给 {@link #exec(String, HttpStatement, Map, Map)} 方法，
     * 非Map类型payload将返回错误Mono。
     *
     * @param appName       目标应用名称
     * @param httpStatement 请求映射信息，包含URI、HTTP方法等
     * @param headerMap     自定义请求头键值对
     * @param payload       请求体对象，可以是Map或任意POJO
     * @return 响应体字符串的Mono
     */
    @SuppressWarnings("unchecked")
    default Mono<String> exec(String appName, HttpStatement httpStatement, Map<String, String> headerMap, Object payload) {
        if (payload == null) {
            return exec(appName, httpStatement, headerMap, Collections.emptyMap());
        }
        if (payload instanceof Map<?, ?> map) {
            return exec(appName, httpStatement, headerMap, (Map<String, Object>) map);
        }
        return Mono.error(new IllegalArgumentException("当前RPC执行器不支持非对象请求体"));
    }

    /**
     * 使用Map参数执行RPC请求，并返回包含原始响应体和解析后Map的 {@link RpcResponse}。
     * <p>
     * 在parallel调度器上将原始JSON字符串解析为Map，避免阻塞调用线程。
     *
     * @param appName       目标应用名称
     * @param httpStatement 请求映射信息，包含URI、HTTP方法等
     * @param headerMap     自定义请求头键值对
     * @param paramMap      请求参数键值对
     * @return 包含原始响应体和解析后Map的 RpcResponse Mono
     */
    default Mono<RpcResponse> execForResponse(String appName,
                                              HttpStatement httpStatement,
                                              Map<String, String> headerMap,
                                              Map<String, Object> paramMap) {
        // 已知使用默认 parallel 池，属非热点链路，暂不动（见方案 4.2.4，性能优化 T5 范围界定）
        return exec(appName, httpStatement, headerMap, paramMap)
                .publishOn(Schedulers.parallel())
                .map(RpcResponse::fromRawBody);
    }

    /**
     * 使用通用Object请求体执行RPC请求，并返回包含原始响应体和解析后Map的 {@link RpcResponse}。
     * <p>
     * 在parallel调度器上将原始JSON字符串解析为Map，避免阻塞调用线程。
     *
     * @param appName       目标应用名称
     * @param httpStatement 请求映射信息，包含URI、HTTP方法等
     * @param headerMap     自定义请求头键值对
     * @param payload       请求体对象，可以是Map或任意POJO
     * @return 包含原始响应体和解析后Map的 RpcResponse Mono
     */
    default Mono<RpcResponse> execForResponse(String appName,
                                              HttpStatement httpStatement,
                                              Map<String, String> headerMap,
                                              Object payload) {
        // 已知使用默认 parallel 池，属非热点链路，暂不动（见方案 4.2.4，性能优化 T5 范围界定）
        return exec(appName, httpStatement, headerMap, payload)
                .publishOn(Schedulers.parallel())
                .map(RpcResponse::fromRawBody);
    }

    /**
     * 获取当前执行器支持的RPC协议类型。
     *
     * @return RPC类型枚举，如 HTTP、gRPC 等
     */
    RpcTypeEnum getType();
}
