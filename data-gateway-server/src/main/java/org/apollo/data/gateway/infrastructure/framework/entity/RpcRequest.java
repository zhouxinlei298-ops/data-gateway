package org.apollo.data.gateway.infrastructure.framework.entity;

import lombok.Data;
import org.springframework.http.HttpMethod;

import java.io.Serial;
import java.io.Serializable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * description: RPC请求数据
 *
 * @author zhouxinlei
 * @since 2025-06-06 13:44:59
 */
@Data
public class RpcRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 2449405899970804577L;

    private Map<String, String> headers = new ConcurrentHashMap<>();

    private String url;

    private HttpMethod method;

    private RequestBodyData body;

    public void addHeader(String key, String value) {
        headers.put(key, value);
    }
}
