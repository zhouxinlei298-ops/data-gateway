package org.apollo.data.gateway.domain.model.vo.api;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 模型数据VO对象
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
@Schema(description = "模型数据VO对象")
public class ApiModelDataVO implements Serializable {

    private static final long serialVersionUID = 4127122115894398307L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "模型ID")
    private Long modelId;

    @Schema(description = "标签")
    private String tags;

    @Schema(description = "数据类型：request-请求参数，response-响应参数")
    private String dataType;

    @Schema(description = "数据类型名称")
    private String dataTypeName;

    @Schema(description = "字段编码")
    private String fieldCode;

    @Schema(description = "字段名称")
    private String fieldName;

    @Schema(description = "字段类型：STRING、NUMBER、BOOLEAN、ARRAY、OBJECT等")
    private String fieldType;

    @Schema(description = "字段类型名称")
    private String fieldTypeName;

    @Schema(description = "字段路径（JSONPath格式）")
    private String fieldPath;

    @Schema(description = "默认值")
    private String defaultValue;

    @Schema(description = "数据格式：date、date-time、email等")
    private String dataFormat;

    @Schema(description = "数据格式名称")
    private String dataFormatName;

    @Schema(description = "是否必填")
    private Boolean required;

    @Schema(description = "是否必填名称")
    private String requiredName;

    @Schema(description = "最小值", example = "1.00")
    private BigDecimal minimum;

    @Schema(description = "最小长度", example = "1")
    private Integer minLength;

    @Schema(description = "最大值", example = "1.00")
    private BigDecimal maximum;

    @Schema(description = "最大长度", example = "1")
    private Integer maxLength;

    @Schema(description = "枚举值（JSON数组）")
    private String enumValues;

    @Schema(description = "版本号")
    private String version;

    @Schema(description = "状态：1-启用，2-停用，3-已删除")
    private Boolean status;

    @Schema(description = "创建人")
    private String createdBy;

    @Schema(description = "创建时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createdAt;

    @Schema(description = "更新人")
    private String updatedBy;

    @Schema(description = "租户范围集合")
    private List<ModelDataScopeVO> tenantScopeList;

    @Schema(description = "更新时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updatedAt;

    public String getRequiredName() {
        return required ? "是" : "否";
    }
}
