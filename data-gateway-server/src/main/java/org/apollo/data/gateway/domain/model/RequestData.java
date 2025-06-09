package org.apollo.data.gateway.domain.model;

import lombok.Data;
import org.apollo.data.gateway.domain.constant.enums.FieldTypeEnum;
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

    private static final long serialVersionUID = 2368221557290107779L;
    private MultiValueMap<String, String> headers = new LinkedMultiValueMap<>();

    private String url;

    private HttpMethod method;

    private Object body;

    private FieldTypeEnum bodyType;

    /**
     * 是否加密
     */
    private boolean isEncrypt;

    public void addHeader(String key, String value) {
        headers.add(key, value);
    }
}
