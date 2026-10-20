package org.apollo.open.docking.entity;

import java.io.Serializable;
import java.util.Set;
import java.util.TreeMap;

import lombok.*;
import lombok.experimental.Accessors;

/**
 * 短信发送请求对象
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-03-05 14:28:13
 * @see Serializable
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
public class SmsSendRequest implements Serializable {

    private static final long serialVersionUID = -1674936269602976475L;

    private String requestId;

    private Set<String> phones;

    private TreeMap<String, Object> templateParams;

    private String smsTemplate;

}
