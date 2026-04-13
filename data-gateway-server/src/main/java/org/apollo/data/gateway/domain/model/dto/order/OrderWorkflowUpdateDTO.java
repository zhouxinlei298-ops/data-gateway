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
 * 订单工作流更新对象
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
@Schema(description = "订单工作流更新对象")
public class OrderWorkflowUpdateDTO implements Serializable {

    private static final long serialVersionUID = 2838372692408437758L;
    @Schema(description = "主键ID", example = "1")
    @NotNull(message = "主键ID不能为空")
    private Long id;

    @Schema(description = "工作流定义key")
    @NotEmpty(message = "工作流定义key不能为空")
    private String workflowDefinitionKey;

    @Schema(description = "工作流名称")
    @NotEmpty(message = "工作流名称不能为空")
    private String workflowName;

    @Schema(description = "主模型编码")
    @NotEmpty(message = "主模型编码不能为空")
    private String subjectModelCode;

    @Schema(description = "主模型名称")
    private String subjectModelName;

    @Schema(description = "状态：1-启用，0-禁用")
    @NotNull(message = "状态不能为空")
    private Boolean status;

}
