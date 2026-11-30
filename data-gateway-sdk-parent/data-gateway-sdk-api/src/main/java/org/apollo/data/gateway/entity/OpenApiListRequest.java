package org.apollo.data.gateway.entity;

import java.io.Serializable;
import java.util.List;

import lombok.*;
import lombok.experimental.Accessors;

/**
 * 对外统一接口集合请求参数
 *
 * @author zhouxinlei
 * @since 2023-12-18 14:15:26
 * @see Serializable
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
public class OpenApiListRequest<T> implements Serializable {

    private static final long serialVersionUID = -8999511137764336776L;

    private List<T> dataList;

}
