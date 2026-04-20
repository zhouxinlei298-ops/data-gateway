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
 * 订单工作流任务保存对象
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
@Schema(description = "订单工作流任务保存对象")
public class OrderWorkflowTaskSaveDTO implements Serializable {

    private static final long serialVersionUID = 5184041111259584173L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "订单工作流id", example = "1")
    private Long orderWorkflowId;

    @Schema(description = "任务类型：1-开始任务，2-普通任务，3-结束任务")
    private Integer taskType;

    @Schema(description = "任务编码")
    private String taskCode;

    @Schema(description = "任务名称")
    private String taskName;

    @Schema(description = "状态：1-启用，0-禁用")
    private Boolean status;

}
