package org.apollo.data.gateway.domain.model.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;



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
 * 订单工作流任务更新对象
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
@Schema(description = "订单工作流任务更新对象")
public class OrderWorkflowTaskUpdateDTO implements Serializable {

    private static final long serialVersionUID = -6664764665336969526L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "订单工作流id", example = "1")
    @NotNull(message = "订单工作流id不能为空")
    private Long orderWorkflowId;

    @Schema(description = "任务类型：1-开始任务，2-普通任务，3-结束任务")
    @NotNull(message = "任务类型不能为空")
    private Integer taskType;

    @Schema(description = "任务编码")
    @NotEmpty(message = "任务编码不能为空")
    private String taskCode;

    @Schema(description = "任务名称")
    private String taskName;

    @Schema(description = "状态：1-启用，0-禁用")
    @NotNull(message = "状态不能为空")
    private Boolean status;

}
