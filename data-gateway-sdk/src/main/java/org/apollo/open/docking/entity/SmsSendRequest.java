package org.apollo.open.docking.entity;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.Set;
import java.util.TreeMap;

/**
 * description: 短信发送请求对象
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-03-05 14:28:13
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@ApiModel(value = "SmsSendRequest", description = "短信发送请求对象")
public class SmsSendRequest implements Serializable {

    private static final long serialVersionUID = -1674936269602976475L;
    @ApiModelProperty(value = "请求id")
    private String requestId;

    @ApiModelProperty(value = "短信手机号码")
    private Set<String> phones;

    @ApiModelProperty(value = "短信数据")
    private TreeMap<String,Object> templateParams;

    @ApiModelProperty(value = "短信模板")
    private String smsTemplate;


}
