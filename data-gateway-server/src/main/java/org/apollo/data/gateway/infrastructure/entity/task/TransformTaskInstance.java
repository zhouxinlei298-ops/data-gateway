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
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * <p>
 * 数据转换任务实例
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_transform_task_instance")
@ApiModel(value = "TransformTaskInstance对象", description = "数据转换任务实例")
public class TransformTaskInstance implements Serializable {

    private static final long serialVersionUID = 4692699980773911639L;
    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @ApiModelProperty("年月")
    @TableField(value = "month")
    private LocalDate month;

    @ApiModelProperty("任务唯一标识")
    @TableField("task_id")
    private String taskId;

    @ApiModelProperty("任务名称")
    @TableField("task_name")
    private String taskName;

    @ApiModelProperty("RPC类型：http,dubbo,websocket")
    @TableField("rpc_type")
    @EchoField(target = "rpcTypeName", api = EchoConstant.DICT_BEAN_NAME, dictType = "rpcType")
    private String rpcType;

    @ApiModelProperty("RPC类型名称")
    @TableField(exist = false)
    private String rpcTypeName;

    @ApiModelProperty("请求URL")
    @TableField("request_url")
    private String requestUrl;

    @ApiModelProperty("请求格式：JSON、XML、FORM等")
    @TableField("request_format")
    @EchoField(target = "requestFormatName", api = EchoConstant.DICT_BEAN_NAME, dictType = "requestFormat")
    private String requestFormat;

    @ApiModelProperty("请求格式名称")
    @TableField(exist = false)
    private String requestFormatName;

    @ApiModelProperty("请求方法：GET、POST、PUT、DELETE等")
    @TableField("request_method")
    @EchoField(target = "requestMethodName", api = EchoConstant.DICT_BEAN_NAME, dictType = "requestMethod")
    private String requestMethod;

    @ApiModelProperty("请求方法名称")
    @TableField(exist = false)
    private String requestMethodName;

    @ApiModelProperty("请求头")
    @TableField("request_headers")
    private String requestHeaders;

    @ApiModelProperty("源数据")
    @TableField("source_data")
    private String sourceData;

    @ApiModelProperty("源解密数据")
    @TableField("source_decrypt_data")
    private String sourceDecryptData;

    @ApiModelProperty("目标数据")
    @TableField("target_data")
    private String targetData;

    @ApiModelProperty("目标解密数据")
    @TableField("target_decrypt_data")
    private String targetDecryptData;

    @ApiModelProperty("重试次数")
    @TableField("retry_count")
    private Integer retryCount;

    @ApiModelProperty("最大重试次数")
    @TableField("max_retries")
    private Integer maxRetries;

    @ApiModelProperty("状态：1-待处理，2-处理中，3-成功，4-失败")
    @TableField("status")
    private Integer status;

    @ApiModelProperty("创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @ApiModelProperty("更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @ApiModelProperty("源API模型编码")
    @TableField(exist = false)
    private String sourceModelCode;

    @ApiModelProperty("源API模型名称")
    @TableField(exist = false)
    private String sourceModelName;

    @ApiModelProperty("目标应用名称")
    @TableField(exist = false)
    private String targetAppName;

    @ApiModelProperty("目标API模型编码")
    @TableField(exist = false)
    private String targetModelCode;

    @ApiModelProperty("目标API模型名称")
    @TableField(exist = false)
    private String targetModelName;

    @ApiModelProperty("目标API响应Schema定义")
    @TableField(exist = false)
    private String targetResponseStructureDefinition;
}
