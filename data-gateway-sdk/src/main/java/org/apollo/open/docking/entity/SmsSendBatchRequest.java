package org.apollo.open.docking.entity;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.List;

/**
 * description: 批量发送短信对象
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-03-05 13:58:12
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@ApiModel(value = "SmsSendBatchRequest", description = "批量发送短信请求对象")
public class SmsSendBatchRequest implements Serializable {

    private static final long serialVersionUID = -5999042204872701286L;
    @ApiModelProperty(value = "短信发送集合")
    private List<SmsSendRequest> smsSendList;

}
