package org.apollo.data.gateway.domain.model.dto.mapping;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 数据映射规则更新对象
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
@Schema(description = "数据映射规则更新对象")
public class DataMappingUpdateDTO implements Serializable {

    private static final long serialVersionUID = 2517381451467558141L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "API模型编码")
    private String modelCode;

    @Schema(description = "映射名称")
    private String mappingName;

    @Schema(description = "映射类型：request-请求参数，response-响应参数")
    private String mappingType;

    @Schema(description = "状态：0-禁用，1-启用")
    private Boolean status;

}
