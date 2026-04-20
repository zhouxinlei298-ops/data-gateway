package org.apollo.data.gateway.domain.model.vo.order;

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

/**
 * <p>
 * 订单实例VO对象
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:15
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "订单实例VO对象")
public class OrderInstanceVO implements Serializable {

    private static final long serialVersionUID = -5632450076764258061L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "租户ID")
    private String tenantId;

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "订单名称")
    private String orderName;

    @Schema(description = "工作流定义key")
    private String workflowDefinitionKey;

    @Schema(description = "工作流名称")
    private String workflowName;

    @Schema(description = "订单状态：0-未完成，1-已完成")
    private Boolean orderStatus;

    @Schema(description = "订单状态名称")
    private String orderStatusName;

    @Schema(description = "状态：1-启用，0-禁用")
    private Boolean status;

    @Schema(description = "创建时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createdAt;

    @Schema(description = "更新时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updatedAt;

    public String getOrderStatusName() {
        return Boolean.TRUE.equals(orderStatus) ? "已完成" : "未完成";
    }
}
