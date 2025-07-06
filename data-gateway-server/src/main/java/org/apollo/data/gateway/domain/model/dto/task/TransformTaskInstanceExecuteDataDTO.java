package org.apollo.data.gateway.domain.model.dto.task;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * <p>
 * 数据转换任务实例执行对象
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@ApiModel(value = "TransformTaskInstanceExecuteDataDTO", description = "数据转换任务实例执行对象")
public class TransformTaskInstanceExecuteDataDTO implements Serializable {

    private static final long serialVersionUID = 443852766204684214L;
    @ApiModelProperty(value = "主键ID", example = "1")
    @NotNull(message = "任务实例不能为空")
    private Long id;

    @ApiModelProperty(value = "任务唯一标识")
    @NotEmpty(message = "任务唯一标识不能为空")
    private String taskId;

    @ApiModelProperty("任务名称")
    private String taskName;

    @ApiModelProperty(value = "RPC类型：http,dubbo,websocket")
    @NotEmpty(message = "RPC类型不能为空")
    private String rpcType;

    @ApiModelProperty(value = "请求URL")
    @NotEmpty(message = "请求URL不能为空")
    private String requestUrl;

    @ApiModelProperty(value = "请求头")
    @NotEmpty(message = "请求Header不能为空")
    private String requestHeaders;

    @ApiModelProperty(value = "目标数据")
    @NotEmpty(message = "目标数据不能为空")
    private String targetData;

    @ApiModelProperty(value = "目标解密数据")
    private String targetDecryptData;

}
