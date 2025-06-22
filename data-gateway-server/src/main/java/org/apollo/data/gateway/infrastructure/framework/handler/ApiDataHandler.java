package org.apollo.data.gateway.infrastructure.framework.handler;

import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;

/**
 * description: Api Data Handler
 *
 * @author zhouxinlei
 * @since 2025-06-09 14:01:25
 */
public interface ApiDataHandler {

    Object handle(ServerApiDataExchange exchange);

}
