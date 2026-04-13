package org.apollo.data.gateway.domain.model.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;


import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.ToString;
import lombok.experimental.Accessors;

/**
 * <p>
 * 订单模型匹配DTO对象
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-30 15:54:53
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "订单模型匹配DTO对象")
public class OrderModelMatchDTO implements Serializable {

    private static final long serialVersionUID = 5366608439370223699L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "模型编码")
    private String modelCode;

    @Schema(description = "模型名称")
    private String modelName;

    @Schema(description = "订单字段")
    private String orderField;

    @Schema(description = "订单字段名称")
    private String orderFieldName;

    @Schema(description = "状态：1-启用，0-禁用")
    private Boolean status;

}
