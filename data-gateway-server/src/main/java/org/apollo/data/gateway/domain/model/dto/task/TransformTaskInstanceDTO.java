package org.apollo.data.gateway.domain.model.dto.task;

import com.baomidou.mybatisplus.annotation.TableField;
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

/**
 * <p>
 * 数据转换任务实例DTO对象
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
@ApiModel(value = "TransformTaskInstanceDTO", description = "数据转换任务实例DTO对象")
public class TransformTaskInstanceDTO implements Serializable {

    private static final long serialVersionUID = -5004401242088813276L;
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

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

    @ApiModelProperty(value = "请求URL")
    private String requestUrl;

    @ApiModelProperty(value = "请求格式：JSON、XML、FORM等")
    private String requestFormat;

    @ApiModelProperty(value = "请求方法：GET、POST、PUT、DELETE等")
    private String requestMethod;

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


}
