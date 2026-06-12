package org.apollo.data.gateway.domain.model.dto.mapping;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 映射通用规则更新对象。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "映射通用规则更新对象")
public class MappingRuleUpdateDTO implements Serializable {

    private static final long serialVersionUID = -6560915594070382300L;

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
}
