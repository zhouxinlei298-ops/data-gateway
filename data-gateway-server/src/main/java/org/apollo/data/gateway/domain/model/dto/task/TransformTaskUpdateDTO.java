package org.apollo.data.gateway.domain.model.dto.task;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import lombok.experimental.Accessors;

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
@Schema(description = "数据转换任务表更新对象")
public class TransformTaskUpdateDTO implements Serializable {

    private static final long serialVersionUID = 8234770040875441934L;
    @Schema(description = "主键ID", example = "1")
    @NotNull(message = "id不能为空")
    private Long id;

    @Schema(description = "任务唯一标识")
    private String taskId;

    @Schema(description = "任务名称")
    @NotEmpty(message = "任务名称不能为空")
    private String taskName;

    @Schema(description = "源应用ID", example = "1")
    @NotEmpty(message = "源应用不能为空")
    private String sourceAppId;

    @Schema(description = "目标应用ID", example = "1")
    @NotEmpty(message = "目标应用不能为空")
    private String targetAppId;

    @Schema(description = "源模型编码")
    @NotEmpty(message = "源模型不能为空")
    private String sourceModelCode;

    @Schema(description = "目标模型编码")
    @NotEmpty(message = "目标模型不能为空")
    private String targetModelCode;

    @Schema(description = "目标入参规则")
    @NotEmpty(message = "目标入参规则不能为空")
    private String targetParamRuleSchema;

    @Schema(description = "目标入参规则模板编码")
    private String targetParamRuleTemplateCode;

    @Schema(description = "请求数据转换：0-禁用（直接透传），1-启用（映射转换）")
    @NotNull(message = "请求数据转换不能为空")
    private Boolean requestTransform;

    @Schema(description = "请求字段映射列表")
    private List<TaskFieldMappingDTO> requestFieldMappingList;

    @Schema(description = "目标请求是否加密：0-无需处理，1-重新加密后调用目标接口")
    @NotNull(message = "目标请求加密配置不能为空")
    private Boolean requestShouldReEncrypt;

    @Schema(description = "响应数据加密：0-无需处理，1-重新加密")
    @NotNull(message = "响应数据加密配置不能为空")
    private Boolean responseShouldReEncrypt;

    @Schema(description = "响应数据转换：0-禁用（直接透传），1-启用（映射转换）")
    @NotNull(message = "响应数据转换不能为空")
    private Boolean responseTransform;

    @Schema(description = "响应字段映射列表")
    private List<TaskFieldMappingDTO> responseFieldMappingList;

    @Schema(description = "状态：0-禁用，1-启用")
    @NotNull(message = "状态不能为空")
    private Boolean status;

    @Schema(description = "最大重试次数", example = "1")
    @NotNull(message = "最大重试次数不能为空")
    @Min(value = 0, message = "最大重试次数不能小于0")
    private Integer maxRetries;

}
