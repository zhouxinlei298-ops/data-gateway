package org.apollo.data.gateway.domain.model.vo.mapping;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 映射通用规则 VO。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "映射通用规则VO")
public class MappingRuleVO implements Serializable {

    private static final long serialVersionUID = -4143142315458488079L;

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "规则编码")
    private String ruleCode;

    @Schema(description = "规则名称")
    private String ruleName;

    @Schema(description = "规则类型：DEFAULT、CONDITION、COMPOSE、TYPE_CONVERSION")
    private String ruleType;

    @Schema(description = "来源模板ID")
    private Long sourceTemplateId;

    @Schema(description = "规则配置JSON")
    private String ruleConfig;

    @Schema(description = "规则模板参数JSON")
    private String templateParams;

    @Schema(description = "状态：0-禁用，1-启用")
    private Boolean status;

    @Schema(description = "是否系统内置规则")
    private Boolean builtin;

    @Schema(description = "是否允许删除")
    private Boolean deletable;

    @Schema(description = "创建人")
    private String createdBy;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @Schema(description = "更新人")
    private String updatedBy;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
