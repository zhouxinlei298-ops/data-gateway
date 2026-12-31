package org.apollo.data.gateway.infrastructure.entity.task;

import com.baomidou.mybatisplus.annotation.*;
import com.github.sparkzxl.mybatis.enrich.EnrichField;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.apollo.gateway.common.constant.EchoConstant;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 数据转换任务表
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_transform_task")
@Schema(description = "数据转换任务表")
public class TransformTask implements Serializable {

    private static final long serialVersionUID = 5654269363992428138L;
    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @Schema(description = "任务唯一标识")
    @TableField("task_id")
    private String taskId;

    @Schema(description = "任务名称")
    @TableField("task_name")
    private String taskName;

    @Schema(description = "源应用ID")
    @TableField("source_app_id")
    private String sourceAppId;

    @Schema(description = "源应用类型")
    @TableField("source_app_type")
    @EnrichField(ref = "sourceAppTypeName", loader = EchoConstant.DICT_BEAN_NAME, dictType = "applicationType")
    private String sourceAppType;

    @Schema(description = "源应用类型名称")
    @TableField(exist = false)
    private String sourceAppTypeName;

    @Schema(description = "源应用名称")
    @TableField("source_app_name")
    private String sourceAppName;

    @Schema(description = "源API ID")
    @TableField("source_api_id")
    private Long sourceApiId;

    @Schema(description = "目标应用ID")
    @TableField("target_app_id")
    private String targetAppId;

    @Schema(description = "目标应用类型")
    @TableField("target_app_type")
    @EnrichField(ref = "targetAppTypeName", loader = EchoConstant.DICT_BEAN_NAME, dictType = "applicationType")
    private String targetAppType;

    @Schema(description = "目标应用类型")
    @TableField(exist = false)
    private String targetAppTypeName;

    @Schema(description = "目标应用名称")
    @TableField("target_app_name")
    private String targetAppName;

    @Schema(description = "目标API ID")
    @TableField("target_api_id")
    private Long targetApiId;

    @Schema(description = "源模型编码")
    @TableField("source_model_code")
    private String sourceModelCode;

    @Schema(description = "源模型名称")
    @TableField("source_model_name")
    private String sourceModelName;

    @Schema(description = "目标模型编码")
    @TableField("target_model_code")
    private String targetModelCode;

    @Schema(description = "目标模型名称")
    @TableField("target_model_name")
    private String targetModelName;

    @Schema(description = "目标入参规则")
    @TableField("target_param_rule_schema")
    private String targetParamRuleSchema;

    @Schema(description = "目标入参规则模板ID")
    @TableField("target_param_rule_template_id")
    private Long targetParamRuleTemplateId;

    @Schema(description = "请求数据转换：0-禁用（直接透传），1-启用（映射转换）")
    @TableField("request_transform")
    private Boolean requestTransform;

    @Schema(description = "请求数据映射配置ID")
    @TableField("request_mapping_id")
    private Long requestMappingId;

    @Schema(description = "目标请求是否加密：0-无需处理，1-重新加密后调用目标接口")
    @TableField("request_should_re_encrypt")
    private Boolean requestShouldReEncrypt;

    @Schema(description = "响应数据加密：0-无需处理，1-重新加密")
    @TableField("response_should_re_encrypt")
    private Boolean responseShouldReEncrypt;

    @Schema(description = "响应数据转换：0-禁用（直接透传），1-启用（映射转换）")
    @TableField("response_transform")
    private Boolean responseTransform;

    @Schema(description = "响应数据映射配置ID")
    @TableField("response_mapping_id")
    private Long responseMappingId;

    @Schema(description = "状态：0-禁用，1-启用")
    @TableField("status")
    private Boolean status;

    @Schema(description = "最大重试次数")
    @TableField("max_retries")
    private Integer maxRetries;

    @Schema(description = "创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @Schema(description = "更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
