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
 * 映射规则模板更新对象。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "映射规则模板更新对象")
public class MappingRuleTemplateUpdateDTO implements Serializable {

    private static final long serialVersionUID = -5956768537982817525L;

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "模板编码")
    private String templateCode;

    @Schema(description = "模板名称")
    private String templateName;

    @Schema(description = "规则类型：DEFAULT、CONDITION、COMPOSE、TYPE_CONVERSION")
    private String ruleType;

    @Schema(description = "规则配置JSON")
    private String ruleConfig;

    @Schema(description = "模板参数JSON")
    private String templateParams;

    @Schema(description = "排序")
    private Integer sort;

    @Schema(description = "状态：0-禁用，1-启用")
    private Boolean status;

    @Schema(description = "备注")
    private String remark;
}
