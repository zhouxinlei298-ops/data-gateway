package org.apollo.data.gateway.infrastructure.framework.chain;

import org.apollo.data.gateway.infrastructure.framework.web.ServerWebDataExchange;

/**
 * description:
 *
 * @author zhouxinlei
 * @since 2025-06-09 13:49:30
 */
public interface RequestFilterChain {

    Object filter(ServerWebDataExchange exchange);

}
