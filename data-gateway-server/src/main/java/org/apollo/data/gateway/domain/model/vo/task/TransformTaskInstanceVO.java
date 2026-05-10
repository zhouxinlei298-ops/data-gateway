package org.apollo.data.gateway.domain.model.vo.task;

import io.swagger.v3.oas.annotations.media.Schema;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;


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
@Schema(description = "数据转换任务实例VO对象")
public class TransformTaskInstanceVO implements Serializable {

    private static final long serialVersionUID = 7891251889092857772L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "租户ID")
    private String tenantId;

    @Schema(description = "任务唯一标识")
    private String taskId;

    @Schema(description = "任务名称")
    private String taskName;

    @Schema(description = "RPC类型：http,dubbo,websocket")
    private String rpcType;

    @Schema(description = "请求URL")
    private String requestUrl;

    @Schema(description = "请求格式：JSON、XML、FORM等")
    private String requestFormat;

    @Schema(description = "请求方法：GET、POST、PUT、DELETE等")
    private String requestMethod;

    @Schema(description = "请求头")
    private String requestHeaders;

    @Schema(description = "原始请求头")
    private String originalHeaders;

    @Schema(description = "目标请求头")
    private String targetHeaders;

    @Schema(description = "源数据")
    private String sourceData;

    @Schema(description = "源解密数据")
    private String sourceDecryptData;

    @Schema(description = "目标数据")
    private String targetData;

    @Schema(description = "目标解密数据")
    private String targetDecryptData;

    @Schema(description = "重试次数")
    private Integer retryCount;

    @Schema(description = "最大重试次数")
    private Integer maxRetries;

    @Schema(description = "状态：1-待处理，2-处理中，3-成功，4-失败")
    private Integer status;

    @Schema(description = "状态名称")
    private String statusName;

    @Schema(description = "创建时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime createdAt;

    @Schema(description = "更新时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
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
