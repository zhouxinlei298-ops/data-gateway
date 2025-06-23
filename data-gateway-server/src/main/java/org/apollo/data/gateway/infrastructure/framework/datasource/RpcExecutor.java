package org.apollo.data.gateway.infrastructure.framework.datasource;

import org.apollo.data.gateway.infrastructure.framework.datasource.mapping.HttpStatement;
import org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum;

import java.util.Map;

/**
 * description: RPC请求执行器
 *
 * @author zhouxinlei
 * @since 2025-06-16 15:05:53
 */
public interface RpcExecutor {

    String exec(Integer maxRetries, HttpStatement httpStatement, Map<String, String> headerMap, Map<String, Object> paramMap);

    RpcTypeEnum getType();
}
