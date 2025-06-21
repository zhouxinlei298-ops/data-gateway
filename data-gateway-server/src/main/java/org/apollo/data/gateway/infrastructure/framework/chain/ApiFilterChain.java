package org.apollo.data.gateway.infrastructure.framework.chain;

import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;

/**
 * description:
 *
 * @author zhouxinlei
 * @since 2025-06-09 13:49:30
 */
public interface ApiFilterChain {

    Object filter(ServerApiDataExchange exchange);

}
