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

/**
 * <p>
 * 订单工作流DTO对象
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "订单工作流DTO对象")
public class OrderWorkflowDTO implements Serializable {

    private static final long serialVersionUID = 1292197972273631769L;
    @Schema(description = "工作流定义key")
    private String workflowDefinitionKey;

    @Schema(description = "工作流名称")
    private String workflowName;

    @Schema(description = "主模型编码")
    private String subjectModelCode;

    @Schema(description = "主模型名称")
    private String subjectModelName;

    @Schema(description = "状态：1-启用，0-禁用")
    private Boolean status;

}
