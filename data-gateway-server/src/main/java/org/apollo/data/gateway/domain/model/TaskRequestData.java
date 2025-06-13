package org.apollo.data.gateway.domain.model;

import lombok.Data;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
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
public class TaskRequestData implements Serializable {

    private static final long serialVersionUID = -5585258393984523187L;

    private TransformTask transformTask;

    private MultiValueMap<String, String> headers = new LinkedMultiValueMap<>();

    private String url;

    private HttpMethod method;

    private RequestBodyData bodyData;

    public void addHeader(String key, String value) {
        headers.add(key, value);
    }
}
