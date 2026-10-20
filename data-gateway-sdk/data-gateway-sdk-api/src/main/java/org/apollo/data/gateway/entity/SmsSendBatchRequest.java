package org.apollo.data.gateway.entity;

import java.io.Serializable;
import java.util.List;

import lombok.*;
import lombok.experimental.Accessors;

/**
 * 批量发送短信对象
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-03-05 13:58:12
 * @see Serializable
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
public class SmsSendBatchRequest implements Serializable {

    private static final long serialVersionUID = -5999042204872701286L;

    private List<SmsSendRequest> smsSendList;

}
