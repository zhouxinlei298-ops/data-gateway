package org.apollo.data.gateway.entity;

import java.io.Serializable;

import lombok.*;
import lombok.experimental.Accessors;

/**
 * 对外统一接口单一对象请求参数
 *
 * @author zhouxinlei
 * @since 2023-12-18 14:14:26
 * @see Serializable
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
public class OpenApiDataRequest<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    private T dataInfo;

}
