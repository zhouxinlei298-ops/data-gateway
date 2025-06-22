package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;

/**
 * description: API过滤器
 *
 * @author zhouxinlei
 * @since 2025-06-09 13:48:43
 */
public interface ApiFilter {

    Object filter(ServerApiDataExchange exchange, ApiFilterChain chain);

}
