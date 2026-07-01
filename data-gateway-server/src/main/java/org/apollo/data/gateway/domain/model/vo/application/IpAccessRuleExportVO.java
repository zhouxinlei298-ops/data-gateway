package org.apollo.data.gateway.domain.model.vo.application;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * IP访问规则导出VO对象
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-29
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "IP访问规则导出VO对象")
public class IpAccessRuleExportVO implements Serializable {

    private static final long serialVersionUID = 4926798123496015575L;

    @Schema(description = "协议类型:TCP")
    private String protocol;

    @Schema(description = "IP网段（CIDR格式）")
    private String cidrIp;

    @Schema(description = "端口号，可为空表示所有端口")
    private Integer port;

    @Schema(description = "描述信息")
    private String description;

    @Schema(description = "状态：1-启用，0-禁用")
    private Boolean status;
}
