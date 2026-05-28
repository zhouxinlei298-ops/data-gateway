package org.apollo.data.gateway.infrastructure.framework.handler;

import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import reactor.core.publisher.Mono;

/**
 * description: Api Data Handler
 *
 * @author zhouxinlei
 * @since 2025-06-09 14:01:25
 */
public interface ApiDataHandler {

    Mono<Object> handle(ServerApiDataExchange exchange);

}
