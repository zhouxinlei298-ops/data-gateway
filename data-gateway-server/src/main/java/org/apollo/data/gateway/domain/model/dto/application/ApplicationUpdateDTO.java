package org.apollo.data.gateway.domain.model.dto.application;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 应用信息更新对象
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
@Schema(description = "应用信息更新对象")
public class ApplicationUpdateDTO implements Serializable {

    private static final long serialVersionUID = 194536129912675253L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "应用ID")
    private String appId;

    @Schema(description = "应用类型")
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
