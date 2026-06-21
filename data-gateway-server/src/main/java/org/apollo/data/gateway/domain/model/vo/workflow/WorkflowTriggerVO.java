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
 * 工作流触发规则VO。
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
@Schema(description = "工作流触发规则VO")
public class WorkflowTriggerVO implements Serializable {

    private static final long serialVersionUID = -3064602263880323011L;

    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "租户ID")
    private String tenantId;

    @Schema(description = "工作流ID")
    private Long workflowId;

    @Schema(description = "触发类型：API_MODEL/EVENT/MANUAL")
    private String triggerType;

    @Schema(description = "触发类型名称")
    private String triggerTypeName;

    @Schema(description = "开始节点模型编码")
    private String startModelCode;

    @Schema(description = "触发节点编码")
    private String triggerNodeKey;

    @Schema(description = "业务标识编码")
    private String businessKeyCode;

    @Schema(description = "业务标识名称")
    private String businessKeyName;

    @Schema(description = "业务标识取值表达式")
    private String businessKeyExpr;

    @Schema(description = "业务对象名称取值表达式")
    private String businessNameExpr;

    @Schema(description = "匹配条件")
    private String matchCondition;

    @Schema(description = "优先级")
    private Integer priority;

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
}
