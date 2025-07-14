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
import org.apollo.data.gateway.infrastructure.entity.mapping.DataMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 数据转换任务表导出VO对象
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
@ApiModel(value = "TransformTaskExportVO", description = "数据转换任务表导出VO对象")
public class TransformTaskExportVO implements Serializable {

    private static final long serialVersionUID = 9029049690141799041L;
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

    @ApiModelProperty(value = "源应用名称")
    private String sourceAppName;

    @ApiModelProperty(value = "目标应用ID", example = "1")
    private String targetAppId;

    @ApiModelProperty(value = "目标应用类型")
    private String targetAppType;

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

    @ApiModelProperty("请求数据映射配置ID")
    private Long requestMappingId;

    @ApiModelProperty("请求数据映射规则")
    private DataMapping requestDataMapping;

    @ApiModelProperty("请求字段映射集合")
    private List<FieldMapping> requestFieldMappingList;

    @ApiModelProperty("请求数据加密状态：0-无需处理，1-需重新加密")
    private Boolean requestShouldReEncrypt;

    @ApiModelProperty("响应数据加密状态：0-无需处理，1-需重新加密")
    private Boolean responseShouldReEncrypt;

    @ApiModelProperty("响应数据转换：0-禁用（直接透传），1-启用（映射转换）")
    private Boolean responseTransform;

    @ApiModelProperty("响应数据映射配置ID")
    private Long responseMappingId;

    @ApiModelProperty("响应数据映射规则")
    private DataMapping responseDataMapping;

    @ApiModelProperty("响应字段映射集合")
    private List<FieldMapping> responseFieldMappingList;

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

}
