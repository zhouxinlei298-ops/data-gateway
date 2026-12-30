package org.apollo.data.gateway.domain.model.vo.task;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "数据转换任务表VO对象")
public class TransformTaskVO implements Serializable {

    private static final long serialVersionUID = 7761144447871365203L;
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

    @Schema(description = "源应用类型名称")
    private String sourceAppTypeName;

    @Schema(description = "源应用名称")
    private String sourceAppName;

    @Schema(description = "源API ID")
    private Long sourceApiId;

    @Schema(description = "目标应用ID", example = "1")
    private String targetAppId;

    @Schema(description = "目标应用类型")
    private String targetAppType;

    @Schema(description = "目标应用类型名称")
    private String targetAppTypeName;

    @Schema(description = "目标应用名称")
    private String targetAppName;

    @Schema(description = "目标API ID")
    private Long targetApiId;

    @Schema(description = "源模型编码")
    private String sourceModelCode;

    @Schema(description = "源模型名称")
    private String sourceModelName;

    @Schema(description = "目标模型编码")
    private String targetModelCode;

    @Schema(description = "目标模型名称")
    private String targetModelName;

    @Schema(description = "目标入参规则")
    private String targetParamRuleSchema;

    @Schema(description = "目标入参规则模板编码")
    private String targetParamRuleTemplateCode;

    @Schema(description = "请求数据转换：0-禁用（直接透传），1-启用（映射转换）")
    private Boolean requestTransform;

    @Schema(description = "请求数据转换名称")
    private String requestTransformName;

    @Schema(description = "请求数据映射配置ID")
    private Long requestMappingId;

    @Schema(description = "请求字段映射列表")
    private List<TaskFieldMappingVO> requestFieldMappingList;

    @Schema(description = "目标请求是否加密：0-无需处理，1-重新加密后调用目标接口")
    private Boolean requestShouldReEncrypt;

    @Schema(description = "目标请求加密配置名称")
    private String requestShouldReEncryptName;

    @Schema(description = "响应数据加密：0-无需处理，1-重新加密")
    private Boolean responseShouldReEncrypt;

    @Schema(description = "响应数据加密配置名称")
    private String responseShouldReEncryptName;

    @Schema(description = "响应数据转换：0-禁用（直接透传），1-启用（映射转换）")
    private Boolean responseTransform;

    @Schema(description = "请求数据是否加密名称")
    private String responseTransformName;

    @Schema(description = "响应数据映射配置ID")
    private Long responseMappingId;

    @Schema(description = "响应字段映射列表")
    private List<TaskFieldMappingVO> responseFieldMappingList;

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
