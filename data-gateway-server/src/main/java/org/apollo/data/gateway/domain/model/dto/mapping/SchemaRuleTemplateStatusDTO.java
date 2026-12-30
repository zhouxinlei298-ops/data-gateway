package org.apollo.data.gateway.domain.model.dto.mapping;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 结构规则模板启停入参
 *
 * @author zhouxinlei
 * @since 2026-12-30
 */
@Data
@Accessors(chain = true)
@Schema(description = "结构规则模板启停入参")
public class SchemaRuleTemplateStatusDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "模板主键")
    private Long id;

    @Schema(description = "目标状态：true 启用，false 停用")
    private Boolean status;
}
