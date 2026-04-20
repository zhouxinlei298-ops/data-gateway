package org.apollo.data.gateway.infrastructure.framework.entity;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * description: 请求数据参数实体类
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:28:58
 */
@Data
@Accessors(chain = true)
@Schema(description = "请求数据参数实体类")
public class RequestDataParam implements Serializable {

    private static final long serialVersionUID = -7766416235837573512L;
    @Schema(description = "时间戳")
    private String timestamp;

    @Schema(description = "随机数")
    private String nonce;

    @Schema(description = "签名")
    private String sign;

    @Schema(description = "应用ID")
    private String appId;

    @Schema(description = "API模型编码")
    private String code;

    @Schema(description = "请求参数")
    private String param;

}
