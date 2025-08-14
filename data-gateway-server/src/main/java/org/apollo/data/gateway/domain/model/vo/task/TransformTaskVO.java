package org.apollo.data.gateway.domain.model.vo.task;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 数据转换任务表VO对象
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
@ApiModel(value = "TransformTaskVO", description = "数据转换任务表VO对象")
public class TransformTaskVO implements Serializable {

    private static final long serialVersionUID = 7761144447871365203L;
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

    @ApiModelProperty(value = "租户ID")
    private String tenantId;

    @ApiModelProperty(value = "任务唯一标识")
    private String taskId;

    @ApiModelProperty(value = "任务名称")
    private String taskName;

    @ApiModelProperty(value = "源应用ID", example = "1")
    private String sourceAppId;

    @ApiModelProperty(value = "源应用类型")
    private String sourceAppType;

    @ApiModelProperty("源应用类型名称")
    private String sourceAppTypeName;

    @ApiModelProperty(value = "源应用名称")
    private String sourceAppName;

    @ApiModelProperty(value = "目标应用ID", example = "1")
    private String targetAppId;

    @ApiModelProperty(value = "目标应用类型")
    private String targetAppType;

    @ApiModelProperty("目标应用类型名称")
    private String targetAppTypeName;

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

    @ApiModelProperty("请求数据转换：0-禁用（直接透传），1-启用（映射转换）")
    private Boolean requestTransform;

    @ApiModelProperty("请求数据转换名称")
    private String requestTransformName;

    @ApiModelProperty("请求数据映射配置ID")
    private Long requestMappingId;

    @ApiModelProperty("请求字段映射列表")
    private List<TaskFieldMappingVO> requestFieldMappingList;

    @ApiModelProperty("请求数据加密状态：0-无需处理，1-需重新加密")
    private Boolean requestShouldReEncrypt;

    @ApiModelProperty("请求数据加密状态名称")
    private String requestShouldReEncryptName;

    @ApiModelProperty("响应数据加密状态：0-无需处理，1-需重新加密")
    private Boolean responseShouldReEncrypt;

    @ApiModelProperty("响应数据加密状态名称")
    private String responseShouldReEncryptName;

    @ApiModelProperty("响应数据转换：0-禁用（直接透传），1-启用（映射转换）")
    private Boolean responseTransform;

    @ApiModelProperty("请求数据是否加密名称")
    private String responseTransformName;

    @ApiModelProperty("响应数据映射配置ID")
    private Long responseMappingId;

    @ApiModelProperty("响应字段映射列表")
    private List<TaskFieldMappingVO> responseFieldMappingList;

    @ApiModelProperty(value = "状态：0-禁用，1-启用")
    private Boolean status;

    @ApiModelProperty("状态 0禁用,1启用")
    private String statusName;

    @ApiModelProperty(value = "最大重试次数", example = "1")
    private Integer maxRetries;

    @ApiModelProperty(value = "创建时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createdAt;

    @ApiModelProperty(value = "更新时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updatedAt;

    public String getStatusName() {
        return status ? "启用" : "禁用";
    }

    public String getRequestTransformName() {
        return requestTransform ? "映射转换" : "直接透传";
    }

    public String getRequestShouldReEncryptName() {
        return requestShouldReEncrypt ? "重新加密" : "无需处理";
    }

    public String getResponseShouldReEncryptName() {
        return responseShouldReEncrypt ? "重新加密" : "无需处理";
    }

    public String getResponseTransformName() {
        return responseTransform ? "映射转换" : "直接透传";
    }


}
