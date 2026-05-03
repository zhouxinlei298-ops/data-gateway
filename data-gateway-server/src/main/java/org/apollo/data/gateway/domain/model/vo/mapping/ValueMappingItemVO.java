package org.apollo.data.gateway.domain.model.vo.mapping;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 值映射项 VO
 *
 * @author zhouxinlei
 * @since 2026-05-03
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@Schema(description = "值映射项VO")
public class ValueMappingItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "所属值映射规则ID")
    private Long valueMappingId;

    @Schema(description = "源值")
    private String sourceValue;

    @Schema(description = "目标值")
    private String targetValue;

    @Schema(description = "排序")
    private Integer sort;
}
