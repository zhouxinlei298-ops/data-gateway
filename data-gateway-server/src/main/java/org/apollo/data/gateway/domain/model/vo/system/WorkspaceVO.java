package org.apollo.data.gateway.domain.model.vo.system;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * description: 工作台VO对象
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-03-09 09:41:34
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@ApiModel(value = "WorkspaceVO", description = "工作台VO对象")
public class WorkspaceVO implements Serializable {

    private static final long serialVersionUID = -5938030004316898158L;
    @ApiModelProperty(value = "模型数量")
    private Long apiModelCount;

    @ApiModelProperty(value = "应用数量")
    private Long appCount;

    @ApiModelProperty(value = "API数量")
    private Long apiCount;

    @ApiModelProperty(value = "任务数量")
    private Long taskCount;

}
