package org.apollo.data.gateway.domain.model.dto.task;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.*;
import lombok.experimental.Accessors;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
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
@Schema(description = "任务实例执行对象")
public class TaskInstanceExecuteDTO implements Serializable {

    private static final long serialVersionUID = 246336343943591143L;
    @Schema(description = "主键ID", example = "1")
    @NotNull(message = "任务实例不能为空")
    private Long id;

    @Schema(description = "任务唯一标识")
    @NotEmpty(message = "任务唯一标识不能为空")
    private String taskId;

    @Schema(description = "任务名称")
    private String taskName;

    @Schema(description = "RPC类型：http,dubbo,websocket")
    @NotEmpty(message = "RPC类型不能为空")
    private String rpcType;

    @Schema(description = "请求URL")
    @NotEmpty(message = "请求URL不能为空")
    private String requestUrl;

    @Schema(description = "请求头")
    @NotEmpty(message = "请求Header不能为空")
    private String requestHeaders;

    @Schema(description = "目标数据")
    @NotEmpty(message = "目标数据不能为空")
    private String targetData;

    @Schema(description = "目标解密数据")
    private String targetDecryptData;

}
