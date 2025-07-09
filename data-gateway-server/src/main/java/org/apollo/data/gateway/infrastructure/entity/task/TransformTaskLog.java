package org.apollo.data.gateway.infrastructure.entity.task;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.apollo.data.gateway.domain.constant.EchoConstant;
import org.phoenix.annotation.echo.EchoField;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * <p>
 * 任务调用日志
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_transform_task_log")
@ApiModel(value = "TransformTaskLog对象", description = "任务调用日志")
public class TransformTaskLog implements Serializable {

    private static final long serialVersionUID = -2984786903669252670L;
    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @ApiModelProperty("年月")
    @TableField(value = "month")
    private LocalDate month;

    @ApiModelProperty("请求ID")
    @TableField("request_id")
    private Long requestId;

    @ApiModelProperty("任务ID")
    @TableField("task_id")
    private String taskId;

    @ApiModelProperty("任务实例ID")
    @TableField("instance_id")
    private Long instanceId;

    @ApiModelProperty("API模型编码")
    @TableField("model_code")
    private String modelCode;

    @ApiModelProperty("API模型名称")
    @TableField("model_name")
    private String modelName;

    @ApiModelProperty("请求时间")
    @TableField("request_time")
    private LocalDateTime requestTime;

    @ApiModelProperty("响应时间")
    @TableField("response_time")
    private LocalDateTime responseTime;

    @ApiModelProperty("耗时（毫秒）")
    @TableField("duration")
    private Long duration;

    @ApiModelProperty("请求方法：GET、POST、PUT、DELETE等")
    @TableField("request_method")
    @EchoField(target = "requestMethodName", api = EchoConstant.DICT_BEAN_NAME, dictType = "requestMethod")
    private String requestMethod;

    @ApiModelProperty("请求方法名称")
    @TableField(exist = false)
    private String requestMethodName;

    @ApiModelProperty("请求URL")
    @TableField("request_url")
    private String requestUrl;

    @ApiModelProperty("请求头")
    @TableField("request_headers")
    private String requestHeaders;

    @ApiModelProperty("请求体")
    @TableField("request_body")
    private String requestBody;

    @ApiModelProperty("响应状态码")
    @TableField("response_status")
    private Integer responseStatus;

    @ApiModelProperty("响应体")
    @TableField("response_body")
    private String responseBody;

    @ApiModelProperty("错误码")
    @TableField("error_code")
    private String errorCode;

    @ApiModelProperty("错误信息")
    @TableField("error_message")
    private String errorMessage;

    @ApiModelProperty("IP地址")
    @TableField("ip_address")
    private String ipAddress;

    @ApiModelProperty("User-Agent")
    @TableField("user_agent")
    private String userAgent;

    @ApiModelProperty("创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
