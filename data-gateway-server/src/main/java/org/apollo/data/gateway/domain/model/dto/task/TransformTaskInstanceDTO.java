package org.apollo.data.gateway.domain.model.dto.task;

import io.swagger.v3.oas.annotations.media.Schema;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;


import lombok.*;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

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
@Schema(description = "数据转换任务实例DTO对象")
public class TransformTaskInstanceDTO implements Serializable {

    private static final long serialVersionUID = -5004401242088813276L;
    @Schema(description = "主键ID", example = "1")
    private Long id;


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

    @Schema(description = "年月范围查询")
    private LocalDate[] monthRange;


}
