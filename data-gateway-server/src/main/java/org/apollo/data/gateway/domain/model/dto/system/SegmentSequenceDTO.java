package org.apollo.data.gateway.domain.model.dto.system;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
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
@ApiModel(value = "SegmentSequenceDTO", description = "自增序列DTO对象")
public class SegmentSequenceDTO implements Serializable {

    private static final long serialVersionUID = 1548043778167550412L;
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

    @ApiModelProperty(value = "类型")
    private String type;

    @ApiModelProperty(value = "当前id值", example = "1")
    private Long maxId;

    @ApiModelProperty(value = "步长", example = "1")
    private Integer step;

    @ApiModelProperty(value = "描述")
    private String description;

}
