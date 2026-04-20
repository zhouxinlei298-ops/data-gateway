package org.apollo.data.gateway.domain.model.dto.mapping;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 字段映射关系表更新对象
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
@Schema(description = "字段映射关系表更新对象")
public class FieldMappingUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1437228982127826824L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "所属映射规则ID", example = "1")
    private Long mappingId;

    @Schema(description = "源API请求字段定义ID")
    private Long sourceFieldId;

    @Schema(description = "目标API请求字段定义ID")
    private Long targetFieldId;

    @Schema(description = "映射类型（1-普通字段，2-集合字段）")
    private String mappingType;

    @Schema(description = "转换表达式（如：UPPER、TO_DATE等）")
    private String transformExpr;

    @Schema(description = "默认值")
    private String defaultValue;


}
