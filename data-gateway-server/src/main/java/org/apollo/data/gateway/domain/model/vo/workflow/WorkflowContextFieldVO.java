package org.apollo.data.gateway.domain.model.vo.workflow;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.Accessors;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 工作流上下文字段VO。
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
@Schema(description = "工作流上下文字段VO")
public class WorkflowContextFieldVO implements Serializable {

    private static final long serialVersionUID = 7570259500543231332L;

    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "租户ID")
    private String tenantId;

    @Schema(description = "工作流ID")
    private Long workflowId;

    @Schema(description = "字段编码")
    private String fieldKey;

    @Schema(description = "字段名称")
    private String fieldName;

    @Schema(description = "字段类型")
    private String fieldType;

    @Schema(description = "字段类型名称")
    private String fieldTypeName;

    @Schema(description = "取值表达式")
    private String sourceExpr;

    @Schema(description = "提取来源")
    private String extractSource;

    @Schema(description = "提取来源名称")
    private String extractSourceName;

    @Schema(description = "是否必填")
    private Boolean requiredFlag;

    @Schema(description = "是否可搜索")
    private Boolean searchable;

    @Schema(description = "是否可搜索名称")
    private String searchableName;

    @Schema(description = "是否敏感字段")
    private Boolean sensitiveFlag;

    @Schema(description = "是否敏感字段名称")
    private String sensitiveFlagName;

    @Schema(description = "默认值")
    private String defaultValue;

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


    public String getSearchableName() {
        return Boolean.TRUE.equals(searchable) ? "是" : "否";
    }

    public String getSensitiveFlagName() {
        return Boolean.TRUE.equals(sensitiveFlag)  ? "是" : "否";
    }
}
