package org.apollo.data.gateway.domain.model.dto.task;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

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

    private static final long serialVersionUID = 8231898250674584416L;
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

    @ApiModelProperty(value = "任务唯一标识")
    private String taskId;

    @ApiModelProperty(value = "任务名称")
    private String taskName;

    @ApiModelProperty(value = "源应用ID", example = "1")
    private String sourceAppId;

    @ApiModelProperty(value = "源应用编码")
    private String sourceAppCode;

    @ApiModelProperty(value = "源应用名称")
    private String sourceAppName;

    @ApiModelProperty(value = "目标应用ID", example = "1")
    private String targetAppId;

    @ApiModelProperty(value = "目标应用编码")
    private String targetAppCode;

    @ApiModelProperty(value = "目标应用名称")
    private String targetAppName;

    @ApiModelProperty(value = "源API模型编码")
    private String sourceModelCode;

    @ApiModelProperty(value = "源API模型名称")
    private String sourceModelName;

    @ApiModelProperty(value = "目标API模型编码")
    private String targetModelCode;

    @ApiModelProperty(value = "目标API模型名称")
    private String targetModelName;

    @ApiModelProperty("请求数据转换：0-禁用（直接透传），1-启用（执行映射转换）")
    private Boolean requestTransform;

    @ApiModelProperty("请求数据映射配置ID")
    private Long requestMappingId;

    @ApiModelProperty("数据是否加密：0-否，1-是")
    private Boolean encryptStatus;

    @ApiModelProperty("响应数据转换：0-禁用（直接透传），1-启用（执行映射转换）")
    private Boolean responseTransform;

    @ApiModelProperty("响应数据映射配置ID")
    private Long responseMappingId;

    @ApiModelProperty(value = "状态：0-禁用，1-启用")
    private Boolean status;

    @ApiModelProperty(value = "重试次数", example = "1")
    private Integer retryCount;

    @ApiModelProperty(value = "最大重试次数", example = "1")
    private Integer maxRetries;

}
