package org.apollo.data.gateway.domain.model.vo.workflow;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 工作流定义VO。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "工作流定义VO")
public class WorkflowDefinitionVO implements Serializable {

    private static final long serialVersionUID = 1577354428749503770L;

    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "租户ID")
    private String tenantId;

    @Schema(description = "工作流唯一标识")
    private String workflowKey;

    @Schema(description = "工作流名称")
    private String workflowName;

    @Schema(description = "业务类型")
    private String bizType;

    @Schema(description = "业务类型名称")
    private String bizTypeName;

    @Schema(description = "工作流版本")
    private Integer version;

    @Schema(description = "是否启用编排连线")
    private Boolean orchestrationEnabled;

    @Schema(description = "编排连线名称")
    private String orchestrationEnabledName;

    @Schema(description = "状态：0-禁用，1-启用")
    private Boolean status;

    @Schema(description = "状态名称")
    private String statusName;

    @Schema(description = "创建时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createdAt;

    @Schema(description = "更新时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updatedAt;

    public String getStatusName() {
        return Boolean.TRUE.equals(status) ? "启用" : "禁用";
    }

    public String getOrchestrationEnabledName() {
        return Boolean.TRUE.equals(orchestrationEnabled) ? "启用" : "关闭";
    }
}
