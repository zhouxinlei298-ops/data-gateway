package org.apollo.data.gateway.domain.model.vo.task;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * <p>
 * 数据转换任务实例VO对象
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
@ApiModel(value = "TransformTaskInstanceVO", description = "数据转换任务实例VO对象")
public class TransformTaskInstanceVO implements Serializable {

    private static final long serialVersionUID = -8510064760767070826L;
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

    @ApiModelProperty(value = "租户ID")
    private String tenantId;

    @ApiModelProperty("年月")
    @JsonDeserialize(using = LocalDateDeserializer.class)
    @JsonSerialize(using = LocalDateSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private LocalDate month;

    @ApiModelProperty(value = "任务唯一标识")
    private String taskId;

    @ApiModelProperty("任务名称")
    private String taskName;

    @ApiModelProperty(value = "RPC类型：http,dubbo,websocket")
    private String rpcType;

    @ApiModelProperty("RPC类型名称")
    private String rpcTypeName;

    @ApiModelProperty(value = "请求URL")
    private String requestUrl;

    @ApiModelProperty(value = "请求格式：JSON、XML、FORM等")
    private String requestFormat;

    @ApiModelProperty("请求格式名称")
    private String requestFormatName;

    @ApiModelProperty(value = "请求方法：GET、POST、PUT、DELETE等")
    private String requestMethod;

    @ApiModelProperty("请求方法名称")
    private String requestMethodName;

    @ApiModelProperty(value = "请求头")
    private String requestHeaders;

    @ApiModelProperty(value = "源数据")
    private String sourceData;

    @ApiModelProperty(value = "源解密数据")
    private String sourceDecryptData;

    @ApiModelProperty(value = "目标数据")
    private String targetData;

    @ApiModelProperty(value = "目标解密数据")
    private String targetDecryptData;

    @ApiModelProperty("重试次数")
    private Integer retryCount;

    @ApiModelProperty("最大重试次数")
    private Integer maxRetries;

    @ApiModelProperty(value = "状态：1-待处理，2-处理中，3-成功，4-失败")
    private Integer status;

    @ApiModelProperty(value = "状态名称")
    private String statusName;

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
        if (status == null || status == 1) {
            return "待处理";
        } else if (status == 2) {
            return "处理中";
        } else if (status == 3) {
            return "成功";
        } else if (status == 4) {
            return "失败";
        }
        return null;
    }


}
