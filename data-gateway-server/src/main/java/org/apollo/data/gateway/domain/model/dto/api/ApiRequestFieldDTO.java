package org.apollo.data.gateway.domain.model.dto.api;

import io.swagger.v3.oas.annotations.media.Schema;

import com.baomidou.mybatisplus.annotation.TableField;


import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * API请求字段定义DTO对象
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
@Schema(description = "API请求字段定义DTO对象")
public class ApiRequestFieldDTO implements Serializable {

    private static final long serialVersionUID = 2290831753847639997L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "关联API ID")
    private Long apiId;

    @Schema(description = "关联API模型数据ID")
    private Long modelDataId;

    @Schema(description = "字段编码")
    private String fieldCode;

    @Schema(description = "字段名称")
    private String fieldName;

    @Schema(description = "字段类型：STRING、NUMBER、BOOLEAN、BIG_DECIMAL、LOCAL_DATE、LOCAL_DATE_TIME等")
    private String fieldType;

    @Schema(description = "字段路径（JSONPath格式）")
    private String fieldPath;

    @Schema(description = "参数位置：1-QUERY，2-PATH，3-BODY，4-FORM")
    private Integer location;

    @Schema(description = "数据格式：date、date-time、email等")
    private String dataFormat;

    @Schema(description = "是否必填")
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

    @Schema(description = "版本号")
    private String version;

    @Schema(description = "状态：0-禁用，1-启用")
    private Boolean status;

}
