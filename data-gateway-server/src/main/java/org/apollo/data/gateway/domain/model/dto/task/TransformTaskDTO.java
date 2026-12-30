package org.apollo.data.gateway.domain.model.dto.task;

import io.swagger.v3.oas.annotations.media.Schema;


import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 数据转换任务表DTO对象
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
@Schema(description = "数据转换任务表DTO对象")
public class TransformTaskDTO implements Serializable {

    private static final long serialVersionUID = 3580624081726511099L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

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

    @Schema(description = "源API ID")
    private Long sourceApiId;

    @Schema(description = "目标应用ID", example = "1")
    private String targetAppId;

    @Schema(description = "目标应用类型")
    private String targetAppType;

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

    @Schema(description = "请求数据映射配置ID")
    private Long requestMappingId;

    @Schema(description = "目标请求是否加密：0-无需处理，1-重新加密后调用目标接口")
    private Boolean requestShouldReEncrypt;

    @Schema(description = "响应数据加密：0-无需处理，1-重新加密")
    private Boolean responseShouldReEncrypt;

    @Schema(description = "响应数据转换：0-禁用（直接透传），1-启用（映射转换）")
    private Boolean responseTransform;

    @Schema(description = "响应数据映射配置ID")
    private Long responseMappingId;

    @Schema(description = "状态：0-禁用，1-启用")
    private Boolean status;

    @Schema(description = "最大重试次数", example = "1")
    private Integer maxRetries;

}
