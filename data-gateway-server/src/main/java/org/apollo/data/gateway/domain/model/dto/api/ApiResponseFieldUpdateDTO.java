package org.apollo.data.gateway.domain.model.dto.api;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.*;
import lombok.experimental.Accessors;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * <p>
 * API响应字段定义更新对象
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
@Schema(description = "API响应字段定义更新对象")
public class ApiResponseFieldUpdateDTO implements Serializable {

    private static final long serialVersionUID = 5128722330051114815L;
    @Schema(description = "主键ID", example = "1")
    @NotNull(message = "主键ID不能为空")
    private Long id;

    @Schema(description = "关联API ID")
    @NotNull(message = "API不能为空")
    private Long apiId;

    @Schema(description = "关联API模型数据ID")
    @NotNull(message = "API模型数据不能为空")
    private Long modelDataId;

    @Schema(description = "字段编码")
    @NotEmpty(message = "字段编码不能为空")
    private String fieldCode;

    @Schema(description = "字段名称")
    @NotEmpty(message = "字段名称不能为空")
    private String fieldName;

    @Schema(description = "字段类型：STRING、NUMBER、BOOLEAN、BIG_DECIMAL、LOCAL_DATE、LOCAL_DATE_TIME等")
    @NotEmpty(message = "字段类型不能为空")
    private String fieldType;

    @Schema(description = "字段路径（JSONPath格式）")
    @NotEmpty(message = "字段路径不能为空")
    private String fieldPath;

    @Schema(description = "数据格式：date、date-time、email等")
    private String dataFormat;

    @Schema(description = "字段描述")
    private String description;

    @Schema(description = "是否必填")
    @NotNull(message = "是否必填不能为空")
    private Boolean required;

    @Schema(description = "默认值")
    private String defaultValue;

    @Schema(description = "版本号")
    @NotEmpty(message = "版本号不能为空")
    private String version;

    @Schema(description = "状态：0-禁用，1-启用")
    private Boolean status;

}
