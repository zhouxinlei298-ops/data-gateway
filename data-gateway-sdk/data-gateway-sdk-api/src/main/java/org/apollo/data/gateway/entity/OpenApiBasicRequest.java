package org.apollo.data.gateway.entity;

import java.io.Serializable;

import lombok.*;
import lombok.experimental.Accessors;

/**
 * 对外统一接口请求对象
 *
 * @author zhouxinlei
 * @since 2023-12-18 14:14:12
 * @see Serializable
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
public class OpenApiBasicRequest implements Serializable {

    private static final long serialVersionUID = -4838798431516615292L;

    private String code;

    private String param;

}
