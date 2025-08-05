package org.apollo.data.gateway.domain.model.dto.task;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * description: 清理任务实例DTO对象
 *
 * @author zhouxinlei
 * @since 2025-08-05 16:25:17
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@ApiModel(value = "ClearTaskInstanceDTO", description = "清理任务实例DTO对象")
public class ClearTaskInstanceDTO implements Serializable {

    private static final long serialVersionUID = 468354509047222479L;
    @ApiModelProperty(value = "清理方式")
    @NotNull(message = "清理方式不能为空")
    private Integer clearType;

    @ApiModelProperty(value = "是否清理日志")
    @NotNull(message = "是否清理日志不能为空")
    private Boolean clearLog;

}
