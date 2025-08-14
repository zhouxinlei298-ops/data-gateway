package org.apollo.data.gateway.infrastructure.entity.task;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.apollo.gateway.common.constant.EchoConstant;
import org.phoenix.annotation.echo.EchoField;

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
@ApiModel(value = "TransformTask对象", description = "数据转换任务表")
public class TransformTask implements Serializable {

    private static final long serialVersionUID = 5654269363992428138L;
    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @ApiModelProperty("任务唯一标识")
    @TableField("task_id")
    private String taskId;

    @ApiModelProperty("任务名称")
    @TableField("task_name")
    private String taskName;

    @ApiModelProperty("源应用ID")
    @TableField("source_app_id")
    private String sourceAppId;

    @ApiModelProperty("源应用类型")
    @TableField("source_app_type")
    @EchoField(target = "sourceAppTypeName", api = EchoConstant.DICT_BEAN_NAME, dictType = "applicationType")
    private String sourceAppType;

    @ApiModelProperty("源应用类型名称")
    @TableField(exist = false)
    private String sourceAppTypeName;

    @ApiModelProperty("源应用名称")
    @TableField("source_app_name")
    private String sourceAppName;

    @ApiModelProperty("目标应用ID")
    @TableField("target_app_id")
    private String targetAppId;

    @ApiModelProperty("目标应用类型")
    @TableField("target_app_type")
    @EchoField(target = "targetAppTypeName", api = EchoConstant.DICT_BEAN_NAME, dictType = "applicationType")
    private String targetAppType;

    @ApiModelProperty("目标应用类型")
    @TableField(exist = false)
    private String targetAppTypeName;

    @ApiModelProperty("目标应用名称")
    @TableField("target_app_name")
    private String targetAppName;

    @ApiModelProperty("源API模型编码")
    @TableField("source_model_code")
    private String sourceModelCode;

    @ApiModelProperty("源API模型名称")
    @TableField("source_model_name")
    private String sourceModelName;

    @ApiModelProperty("目标API模型编码")
    @TableField("target_model_code")
    private String targetModelCode;

    @ApiModelProperty("目标API模型名称")
    @TableField("target_model_name")
    private String targetModelName;

    @ApiModelProperty("请求数据转换：0-禁用（直接透传），1-启用（映射转换）")
    @TableField("request_transform")
    private Boolean requestTransform;

    @ApiModelProperty("请求数据映射配置ID")
    @TableField("request_mapping_id")
    private Long requestMappingId;

    @ApiModelProperty("请求数据加密状态：0-无需处理，1-需重新加密")
    @TableField("request_should_re_encrypt")
    private Boolean requestShouldReEncrypt;

    @ApiModelProperty("响应数据加密状态：0-无需处理，1-需重新加密")
    @TableField("response_should_re_encrypt")
    private Boolean responseShouldReEncrypt;

    @ApiModelProperty("响应数据转换：0-禁用（直接透传），1-启用（映射转换）")
    @TableField("response_transform")
    private Boolean responseTransform;

    @ApiModelProperty("响应数据映射配置ID")
    @TableField("response_mapping_id")
    private Long responseMappingId;

    @ApiModelProperty("状态：0-禁用，1-启用")
    @TableField("status")
    private Boolean status;

    @ApiModelProperty("最大重试次数")
    @TableField("max_retries")
    private Integer maxRetries;

    @ApiModelProperty("创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @ApiModelProperty("更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
