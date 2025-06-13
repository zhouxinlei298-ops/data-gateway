package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.infrastructure.framework.chain.RequestFilterChain;
import org.apollo.data.gateway.infrastructure.framework.web.ServerWebDataExchange;

/**
 * description:
 *
 * @author zhouxinlei
 * @since 2025-06-09 13:48:43
 */
public interface RequestFilter {

    Object filter(ServerWebDataExchange exchange, RequestFilterChain chain);

}
