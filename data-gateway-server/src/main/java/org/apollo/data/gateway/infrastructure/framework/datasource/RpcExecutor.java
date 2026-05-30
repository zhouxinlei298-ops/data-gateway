package org.apollo.data.gateway.infrastructure.framework.datasource;

import org.apollo.data.gateway.infrastructure.framework.datasource.mapping.HttpStatement;
import org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.Collections;
import java.util.Map;

/**
 * description: RPC请求执行器
 *
 * @author zhouxinlei
 * @since 2025-06-16 15:05:53
 */
public interface RpcExecutor {

    Mono<String> exec(String appName, HttpStatement httpStatement, Map<String, String> headerMap, Map<String, Object> paramMap);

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

    default Mono<RpcResponse> execForResponse(String appName,
                                              HttpStatement httpStatement,
                                              Map<String, String> headerMap,
                                              Map<String, Object> paramMap) {
        return exec(appName, httpStatement, headerMap, paramMap)
                .publishOn(Schedulers.parallel())
                .map(RpcResponse::fromRawBody);
    }

    default Mono<RpcResponse> execForResponse(String appName,
                                              HttpStatement httpStatement,
                                              Map<String, String> headerMap,
                                              Object payload) {
        return exec(appName, httpStatement, headerMap, payload)
                .publishOn(Schedulers.parallel())
                .map(RpcResponse::fromRawBody);
    }

    RpcTypeEnum getType();
}
