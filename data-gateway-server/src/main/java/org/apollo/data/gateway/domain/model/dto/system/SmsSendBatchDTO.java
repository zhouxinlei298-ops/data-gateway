package org.apollo.data.gateway.domain.model.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.*;
import lombok.experimental.Accessors;

import jakarta.validation.constraints.NotNull;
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
@Schema(description = "批量发送短信对象")
public class SmsSendBatchDTO implements Serializable {

    private static final long serialVersionUID = -2147743190121264578L;
    @Schema(description = "短信发送集合")
    @NotNull(message = "短信发送集合不能为空")
    private List<SmsSendDTO> smsSendList;

}
