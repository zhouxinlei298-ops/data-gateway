package org.apollo.data.gateway.infrastructure.framework.entity;

import lombok.Data;
import org.springframework.http.HttpMethod;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.io.Serializable;

/**
 * description: 请求数据
 *
 * @author zhouxinlei
 * @since 2025-06-06 13:44:59
 */
@Data
public class RequestData implements Serializable {

    private static final long serialVersionUID = 3224679805882321758L;
    private MultiValueMap<String, String> headers = new LinkedMultiValueMap<>();

    private String url;

    private HttpMethod method;

    private RequestBodyData body;

    public void addHeader(String key, String value) {
        headers.add(key, value);
    }
}
