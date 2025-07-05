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
 * 数据转换任务表保存对象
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
@ApiModel(value = "TransformTaskSaveDTO", description = "数据转换任务表保存对象")
public class TransformTaskSaveDTO implements Serializable {

    private static final long serialVersionUID = 3746923027321118196L;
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
    private List<FieldMappingDTO> requestFieldMappingList;

    @ApiModelProperty("请求数据是否加密：0-否，1-是")
    @NotNull(message = "请求数据是否加密不能为空")
    private Boolean requestEncryptStatus;

    @ApiModelProperty("响应数据转换：0-禁用（直接透传），1-启用（映射转换）")
    @NotNull(message = "响应数据转换不能为空")
    private Boolean responseTransform;

    @ApiModelProperty("响应字段映射列表")
    private List<FieldMappingDTO> responseFieldMappingList;

    @ApiModelProperty(value = "状态：0-禁用，1-启用")
    @NotNull(message = "状态不能为空")
    private Boolean status;

    @ApiModelProperty(value = "最大重试次数", example = "1")
    @NotNull(message = "最大重试次数不能为空")
    private Integer maxRetries;


    /**
     * description: 字段映射
     *
     * @author zhouxinlei
     * @since 2025-07-05 15:09:03
     */
    @Data
    public static class FieldMappingDTO implements Serializable {

        private static final long serialVersionUID = 6599771444570409942L;
        @ApiModelProperty("源API请求字段定义ID")
        private Long sourceFieldId;

        @ApiModelProperty("源API请求字段编码")
        private String sourceFieldCode;

        @ApiModelProperty("源API请求字段名称")
        private String sourceFieldName;

        @ApiModelProperty("目标API请求字段定义ID")
        private Long targetFieldId;

        @ApiModelProperty("目标API请求字段编码")
        private String targetFieldCode;

        @ApiModelProperty("目标API请求字段编码")
        private String targetFieldName;
    }


}
