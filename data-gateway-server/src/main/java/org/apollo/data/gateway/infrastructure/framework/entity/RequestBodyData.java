package org.apollo.data.gateway.infrastructure.framework.entity;

import lombok.Data;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;

import java.io.Serializable;

/**
 * description: 请求Body数据
 *
 * @author zhouxinlei
 * @since 2025-06-06 13:44:59
 */
@Data
public class RequestBodyData implements Serializable {

    private static final long serialVersionUID = 2974412468429848193L;
    private Object body;

    private SchemaFieldTypeEnum bodyType;

}
