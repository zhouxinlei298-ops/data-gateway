package org.apollo.data.gateway.domain.model.dto.task;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * <p>
 * 数据转换任务表更新对象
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
@ApiModel(value = "TransformTaskUpdateDTO", description = "数据转换任务表更新对象")
public class TransformTaskUpdateDTO implements Serializable {

    private static final long serialVersionUID = 8234770040875441934L;
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

    @ApiModelProperty(value = "任务唯一标识")
    private String taskId;

    @ApiModelProperty(value = "任务名称")
    @NotEmpty(message = "任务名称不能为空")
    private String taskName;

    @ApiModelProperty(value = "源应用ID", example = "1")
    @NotEmpty(message = "源应用不能为空")
    private String sourceAppId;

    @ApiModelProperty(value = "目标应用ID", example = "1")
    @NotEmpty(message = "目标应用不能为空")
    private String targetAppId;

    @ApiModelProperty(value = "API模型编码")
    @NotEmpty(message = "API模型不能为空")
    private String modelCode;

    @ApiModelProperty("请求数据转换：0-禁用（直接透传），1-启用（映射转换）")
    @NotNull(message = "请求数据转换不能为空")
    private Boolean requestTransform;

    @ApiModelProperty("请求字段映射列表")
    private List<TaskFieldMappingDTO> requestFieldMappingList;

    @ApiModelProperty("请求数据加密状态：0-无需处理，1-需重新加密")
    @NotNull(message = "请求数据加密状态不能为空")
    private Boolean requestShouldReEncrypt;

    @ApiModelProperty("响应数据加密状态：0-无需处理，1-需重新加密")
    @NotNull(message = "响应数据加密状态不能为空")
    private Boolean responseShouldReEncrypt;

    @ApiModelProperty("响应数据转换：0-禁用（直接透传），1-启用（映射转换）")
    @NotNull(message = "响应数据转换不能为空")
    private Boolean responseTransform;

    @ApiModelProperty("响应字段映射列表")
    private List<TaskFieldMappingDTO> responseFieldMappingList;

    @ApiModelProperty(value = "状态：0-禁用，1-启用")
    @NotNull(message = "状态不能为空")
    private Boolean status;

    @ApiModelProperty(value = "最大重试次数", example = "1")
    @NotNull(message = "最大重试次数不能为空")
    private Integer maxRetries;

}
