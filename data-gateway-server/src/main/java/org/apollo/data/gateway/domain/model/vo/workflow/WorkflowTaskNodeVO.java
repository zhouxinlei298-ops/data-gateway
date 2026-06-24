package org.apollo.data.gateway.domain.model.vo.workflow;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 工作流任务节点VO。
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
@Schema(description = "工作流任务节点VO")
public class WorkflowTaskNodeVO implements Serializable {

    private static final long serialVersionUID = 4585606954325820262L;

    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "工作流ID")
    private Long workflowId;

    @Schema(description = "节点编码")
    private String nodeKey;

    @Schema(description = "节点名称")
    private String nodeName;

    @Schema(description = "节点类型：START/TASK/GATEWAY/END")
    private String nodeType;

    @Schema(description = "节点类型名称")
    private String nodeTypeName;

    @Schema(description = "源API模型编码")
    private String sourceModelCode;

    @Schema(description = "源API模型名称")
    private String sourceModelName;

    @Schema(description = "运行模式：SYNC/ASYNC")
    private String runMode;

    @Schema(description = "运行模式名称")
    private String runModeName;

    @Schema(description = "重试策略JSON")
    private String retryPolicy;

    @Schema(description = "超时时间，单位秒")
    private Integer timeoutSeconds;

    @Schema(description = "失败策略：STOP/CONTINUE（默认 CONTINUE）")
    private String failStrategy;

    @Schema(description = "失败策略名称")
    private String failStrategyName;

    @Schema(description = "节点触发模式：ONCE/REPEATABLE")
    private String triggerMode;

    @Schema(description = "节点记录标识编码")
    private String recordKeyCode;

    @Schema(description = "节点记录标识名称")
    private String recordKeyName;

    @Schema(description = "节点记录标识取值表达式")
    private String recordKeyExpr;

    @Schema(description = "重复记录策略：UPSERT/REJECT_DUPLICATE/APPEND_VERSION")
    private String repeatPolicy;

    @Schema(description = "完成策略：FIRST_SUCCESS/ALL_SUCCESS/COUNT_REACHED/MANUAL")
    private String completionPolicy;

    @Schema(description = "期望记录数量取值表达式")
    private String expectedCountExpr;

    @Schema(description = "完成信号取值表达式")
    private String completionSignalExpr;

    @Schema(description = "排序")
    private Integer sort;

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
