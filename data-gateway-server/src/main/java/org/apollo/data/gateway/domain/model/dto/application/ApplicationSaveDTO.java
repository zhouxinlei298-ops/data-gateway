package org.apollo.data.gateway.domain.model.dto.application;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.*;
import lombok.experimental.Accessors;

import jakarta.validation.constraints.NotEmpty;
import java.io.Serializable;

/**
 * <p>
 * 应用信息保存对象
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "应用信息保存对象")
public class ApplicationSaveDTO implements Serializable {

    private static final long serialVersionUID = 6200515283240356562L;
    @Schema(description = "应用ID")
    private String appId;

    @Schema(description = "应用类型")
    @NotEmpty(message = "应用类型不能为空")
    private String appType;

    @Schema(description = "应用名称")
    private String appName;

    @Schema(description = "应用描述")
    private String description;

    @Schema(description = "服务端点URL")
    private String endpoint;

    @Schema(description = "RPC类型：http,dubbo,websocket")
    private String rpcType;

}
