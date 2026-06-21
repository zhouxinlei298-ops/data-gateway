package org.apollo.data.gateway.domain.model.dto.mapping;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 值映射项 DTO
 *
 * @author zhouxinlei
 * @since 2026-05-03
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@Schema(description = "值映射项DTO")
public class ValueMappingItemDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "所属值映射规则ID")
    private Long valueMappingId;

    @Schema(description = "源值")
    private String sourceValue;

    @Schema(description = "目标值")
    private String targetValue;

    @Schema(description = "排序")
    private Integer sort;
}
