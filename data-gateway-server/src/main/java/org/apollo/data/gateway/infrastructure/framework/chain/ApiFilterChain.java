package org.apollo.data.gateway.infrastructure.framework.chain;

import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import reactor.core.publisher.Mono;

/**
 * description:
 *
 * @author zhouxinlei
 * @since 2025-06-09 13:49:30
 */
public interface ApiFilterChain {

    Mono<Object> filter(ServerApiDataExchange exchange);

}
