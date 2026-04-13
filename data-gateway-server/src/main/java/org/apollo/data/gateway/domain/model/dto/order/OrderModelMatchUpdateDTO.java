package org.apollo.data.gateway.domain.model.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;
import java.time.LocalDateTime;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.format.annotation.DateTimeFormat;


import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.ToString;
import lombok.experimental.Accessors;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/**
 * <p>
 * 订单模型匹配更新对象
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
@Schema(description = "订单模型匹配更新对象")
public class OrderModelMatchUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1741756756844870392L;
    @Schema(description = "主键ID", example = "1")
    @NotNull(message = "主键ID不能为空")
    private Long id;

    @Schema(description = "模型编码")
    private String modelCode;

    @Schema(description = "模型名称")
    private String modelName;

    @Schema(description = "订单字段")
    @NotEmpty(message = "订单字段不能为空")
    private String orderField;

    @Schema(description = "订单字段名称")
    @NotEmpty(message = "订单字段名称不能为空")
    private String orderFieldName;

    @Schema(description = "状态：1-启用，0-禁用")
    @NotNull(message = "状态不能为空")
    private Boolean status;

}
