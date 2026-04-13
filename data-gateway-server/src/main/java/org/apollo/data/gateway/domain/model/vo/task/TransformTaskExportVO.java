package org.apollo.data.gateway.domain.model.vo.task;

import io.swagger.v3.oas.annotations.media.Schema;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;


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
@Schema(description = "数据转换任务表导出VO对象")
public class TransformTaskExportVO implements Serializable {

    private static final long serialVersionUID = 9029049690141799041L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "租户ID")
    private String tenantId;

    @Schema(description = "任务唯一标识")
    private String taskId;

    @Schema(description = "任务名称")
    private String taskName;

    @Schema(description = "源应用ID", example = "1")
    private String sourceAppId;

    @Schema(description = "源应用类型")
    private String sourceAppType;

    @Schema(description = "源应用名称")
    private String sourceAppName;

    @Schema(description = "目标应用ID", example = "1")
    private String targetAppId;

    @Schema(description = "目标应用类型")
    private String targetAppType;

    @Schema(description = "目标应用名称")
    private String targetAppName;

    @Schema(description = "源API模型编码")
    private String sourceModelCode;

    @Schema(description = "源API模型名称")
    private String sourceModelName;

    @Schema(description = "目标API模型编码")
    private String targetModelCode;

    @Schema(description = "目标API模型名称")
    private String targetModelName;

    @Schema(description = "请求数据转换：0-禁用（直接透传），1-启用（映射转换）")
    private Boolean requestTransform;

    @Schema(description = "请求数据映射配置ID")
    private Long requestMappingId;

    @Schema(description = "请求数据映射规则")
    private DataMapping requestDataMapping;

    @Schema(description = "请求字段映射集合")
    private List<FieldMapping> requestFieldMappingList;

    @Schema(description = "请求数据加密状态：0-无需处理，1-需重新加密")
    private Boolean requestShouldReEncrypt;

    @Schema(description = "响应数据加密状态：0-无需处理，1-需重新加密")
    private Boolean responseShouldReEncrypt;

    @Schema(description = "响应数据转换：0-禁用（直接透传），1-启用（映射转换）")
    private Boolean responseTransform;

    @Schema(description = "响应数据映射配置ID")
    private Long responseMappingId;

    @Schema(description = "响应数据映射规则")
    private DataMapping responseDataMapping;

    @Schema(description = "响应字段映射集合")
    private List<FieldMapping> responseFieldMappingList;

    @Schema(description = "状态：0-禁用，1-启用")
    private Boolean status;

    @Schema(description = "状态 0禁用,1启用")
    private String statusName;

    @Schema(description = "最大重试次数", example = "1")
    private Integer maxRetries;

    @Schema(description = "创建时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createdAt;

    @Schema(description = "更新时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updatedAt;

    public String getStatusName() {
        return status ? "启用" : "禁用";
    }

}
