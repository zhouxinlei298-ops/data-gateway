package org.apollo.data.gateway.domain.model.dto.workflow;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 工作流实例查询DTO。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Data
@Accessors(chain = true)
@Schema(description = "工作流实例查询DTO")
public class WorkflowInstanceQueryDTO implements Serializable {

    private static final long serialVersionUID = 8604289795630403808L;

    @Schema(description = "工作流实例ID")
    private String workflowInstanceId;

    @Schema(description = "工作流标识")
    private String workflowKey;

    @Schema(description = "业务标识编码")
    private String businessKeyCode;

    @Schema(description = "业务标识值")
    private String businessKeyValue;

    @Schema(description = "业务对象名称")
    private String businessObjectName;

    @Schema(description = "状态")
    private String status;

    @Schema(description = "日期范围")
    @JsonDeserialize(contentUsing = LocalDateDeserializer.class)
    @JsonSerialize(contentUsing = LocalDateSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private LocalDate[] dateRange;
}
