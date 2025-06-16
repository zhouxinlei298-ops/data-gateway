package org.apollo.data.gateway.infrastructure.framework.datasource;

import org.apollo.data.gateway.infrastructure.framework.enums.HttpCommandType;
import org.apollo.data.gateway.infrastructure.framework.client.HttpEndpointClient;
import org.apollo.data.gateway.infrastructure.framework.datasource.mapping.HttpStatement;
import org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum;
import org.phoenix.core.support.ArgumentException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * description: HTTP请求执行器
 *
 * @author zhouxinlei
 * @since 2025-06-16 15:07:24
 */
@Component
public class HttpRpcExecutor implements RpcExecutor {

    @Autowired
    private HttpEndpointClient httpEndpointClient;

    @Override
    public String exec(HttpStatement httpStatement, Map<String, String> headerMap, Map<String, Object> paramMap) {
        HttpCommandType httpCommandType = httpStatement.getHttpCommandType();
        String httpStatementUri = httpStatement.getUri();
        String result;
        switch (httpCommandType) {
            case GET:
                result = httpEndpointClient.get(httpStatementUri, headerMap, paramMap);
                break;
            case POST:
                result = httpEndpointClient.post(httpStatementUri, headerMap, paramMap);
                break;
            case PUT:
                result = httpEndpointClient.put(httpStatementUri, headerMap, paramMap);
                break;
            case DELETE:
                result = httpEndpointClient.delete(httpStatementUri, headerMap, paramMap);
                break;
            default:
                throw new ArgumentException("未知HTTP请求方法");
        }
        return result;
    }

    @Override
    public RpcTypeEnum getType() {
        return RpcTypeEnum.HTTP;
    }
}
