package org.apollo.data.gateway.domain.model.dto.mapping;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 结构规则模板切换引用入参
 *
 * @author zhouxinlei
 * @since 2026-12-30
 */
@Data
@Accessors(chain = true)
@Schema(description = "结构规则模板切换引用入参")
public class SchemaRuleSwitchDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "源模板编码")
    private String sourceTemplateCode;

    @Schema(description = "目标模板编码")
    private String targetTemplateCode;
}
