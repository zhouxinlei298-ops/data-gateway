package org.apollo.data.gateway.domain.model.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 自增序列DTO对象
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "自增序列DTO对象")
public class SegmentSequenceDTO implements Serializable {

    private static final long serialVersionUID = 1548043778167550412L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "类型")
    private String type;

    @Schema(description = "当前id值", example = "1")
    private Long maxId;

    @Schema(description = "步长", example = "1")
    private Integer step;

    @Schema(description = "描述")
    private String description;

}
