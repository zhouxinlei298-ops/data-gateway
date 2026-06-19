package org.apollo.data.gateway.domain.model.dto.workflow;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 工作流定义更新DTO。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "工作流定义更新DTO")
public class WorkflowDefinitionUpdateDTO implements Serializable {

    private static final long serialVersionUID = 8548101555379880445L;

    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "工作流唯一标识")
    private String workflowKey;

    @Schema(description = "工作流名称")
    private String workflowName;

    @Schema(description = "业务类型")
    private String bizType;

    @Schema(description = "工作流版本")
    private Integer version;

    @Schema(description = "是否启用编排连线")
    private Boolean orchestrationEnabled;

    @Schema(description = "状态：0-禁用，1-启用")
    private Boolean status;
}
