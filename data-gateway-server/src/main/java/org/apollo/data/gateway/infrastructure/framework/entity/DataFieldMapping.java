package org.apollo.data.gateway.infrastructure.framework.entity;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;
import java.util.Map;

/**
 * <p>
 * API字段映射
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@Schema(description = "API字段映射")
public class DataFieldMapping implements Serializable {

    @Serial
    private static final long serialVersionUID = 4118640620830402005L;
    @Schema(description = "参数编码")
    private String paramCode;

    @Schema(description = "参数路径（JSONPath格式）")
    private String paramPath;

    @Schema(description = "参数类型：STRING、NUMBER、BOOLEAN、BIG_DECIMAL、LOCAL_DATE、LOCAL_DATE_TIME等")
    private String paramType;

    @Schema(description = "是否必填")
    private Boolean required;

    @Schema(description = "默认值")
    private String defaultValue;

    @Schema(description = "值映射规则（sourceValue → targetValue）")
    private Map<String, String> valueMapping;

}
