package org.apollo.data.gateway.domain.model.dto.api;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.*;
import lombok.experimental.Accessors;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * API请求字段定义更新对象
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
@Schema(description = "API请求字段定义更新对象")
public class ApiRequestFieldUpdateDTO implements Serializable {

    private static final long serialVersionUID = 8024907491933569616L;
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

    @Schema(description = "参数位置：1-QUERY，2-PATH，3-BODY，4-FORM")
    @NotNull(message = "参数位置不能为空")
    private Integer location;

    @Schema(description = "数据格式：date、date-time、email等")
    private String dataFormat;

    @Schema(description = "是否必填")
    @NotNull(message = "是否必填不能为空")
    private Boolean required;

    @Schema(description = "默认值")
    private String defaultValue;

    @Schema(description = "最大长度", example = "1")
    private Integer maxLength;

    @Schema(description = "最小长度", example = "1")
    private Integer minLength;

    @Schema(description = "最大值", example = "1.00")
    private BigDecimal maximum;

    @Schema(description = "最小值", example = "1.00")
    private BigDecimal minimum;

    @Schema(description = "枚举值（JSON数组）")
    private String enumValues;

    @Schema(description = "参数描述")
    private String description;

    @Schema(description = "值映射规则ID")
    private Long valueMappingId;

    @Schema(description = "版本号")
    @NotEmpty(message = "版本号不能为空")
    private String version;

    @Schema(description = "状态：0-禁用，1-启用")
    @NotNull(message = "状态不能为空")
    private Boolean status;

}
