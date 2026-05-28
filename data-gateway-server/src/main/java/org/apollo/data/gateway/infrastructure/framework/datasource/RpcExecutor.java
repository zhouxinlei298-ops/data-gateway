package org.apollo.data.gateway.infrastructure.framework.datasource;

import org.apollo.data.gateway.infrastructure.framework.datasource.mapping.HttpStatement;
import org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.Map;

/**
 * description: RPC请求执行器
 *
 * @author zhouxinlei
 * @since 2025-06-16 15:05:53
 */
public interface RpcExecutor {

    Mono<String> exec(String appName, HttpStatement httpStatement, Map<String, String> headerMap, Map<String, Object> paramMap);

    default Mono<RpcResponse> execForResponse(String appName,
                                              HttpStatement httpStatement,
                                              Map<String, String> headerMap,
                                              Map<String, Object> paramMap) {
        return exec(appName, httpStatement, headerMap, paramMap)
                .publishOn(Schedulers.parallel())
                .map(RpcResponse::fromRawBody);
    }

    RpcTypeEnum getType();
}
