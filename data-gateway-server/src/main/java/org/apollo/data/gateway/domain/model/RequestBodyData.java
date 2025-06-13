package org.apollo.data.gateway.domain.model;

import lombok.Data;
import org.apollo.data.gateway.domain.constant.enums.FieldTypeEnum;
import org.springframework.http.HttpMethod;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.io.Serializable;

/**
 * description: 请求Body数据
 *
 * @author zhouxinlei
 * @since 2025-06-06 13:44:59
 */
@Data
public class RequestBodyData implements Serializable {

    private static final long serialVersionUID = 328546674656283033L;
    private Object body;

    private FieldTypeEnum bodyType;

}
