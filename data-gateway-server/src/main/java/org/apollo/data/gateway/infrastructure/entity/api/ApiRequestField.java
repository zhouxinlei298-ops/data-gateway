package org.apollo.data.gateway.infrastructure.entity.api;

import com.github.sparkzxl.mybatis.echo.EchoField;
import io.swagger.v3.oas.annotations.media.Schema;

import com.baomidou.mybatisplus.annotation.*;


import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.apollo.gateway.common.constant.EchoConstant;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * <p>
 * API请求字段定义
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_api_request_field")
@Schema(description = "API请求字段定义")
public class ApiRequestField implements Serializable {

    private static final long serialVersionUID = -2006096963818488397L;
    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @Schema(description = "关联API ID")
    @TableField("api_id")
    private Long apiId;

    @Schema(description = "关联API模型数据ID")
    @TableField("model_data_id")
    private Long modelDataId;

    @Schema(description = "字段编码")
    @TableField("field_code")
    private String fieldCode;

    @Schema(description = "字段名称")
    @TableField("field_name")
    private String fieldName;

    @Schema(description = "字段类型：STRING、NUMBER、BOOLEAN、ARRAY、OBJECT等")
    @TableField("field_type")
    @EchoField(ref = "fieldTypeName", api = EchoConstant.DICT_BEAN_NAME, dictType = "fieldType")
    private String fieldType;

    @Schema(description = "字段类型名称")
    @TableField(exist = false)
    private String fieldTypeName;

    @Schema(description = "字段路径（JSONPath格式）")
    @TableField("field_path")
    private String fieldPath;

    @Schema(description = "参数位置：1-QUERY，2-PATH，3-BODY，4-FORM")
    @TableField("location")
    @EchoField(ref = "locationName", api = EchoConstant.DICT_BEAN_NAME, dictType = "paramLocation")
    private Integer location;

    @Schema(description = "参数位置名称")
    @TableField(exist = false)
    private String locationName;

    @Schema(description = "数据格式：date、date-time、email等")
    @TableField("data_format")
    @EchoField(ref = "dataFormatName", api = EchoConstant.DICT_BEAN_NAME, dictType = "fieldDataFormat")
    private String dataFormat;

    @Schema(description = "数据格式名称")
    @TableField(exist = false)
    private String dataFormatName;

    @Schema(description = "是否必填")
    @TableField("required")
    private Boolean required;

    @Schema(description = "默认值")
    @TableField("default_value")
    private String defaultValue;

    @Schema(description = "最大长度")
    @TableField("max_length")
    private Integer maxLength;

    @Schema(description = "最小长度")
    @TableField("min_length")
    private Integer minLength;

    @Schema(description = "最大值")
    @TableField("maximum")
    private BigDecimal maximum;

    @Schema(description = "最小值")
    @TableField("minimum")
    private BigDecimal minimum;

    @Schema(description = "枚举值（JSON数组）")
    @TableField("enum_values")
    private String enumValues;

    @Schema(description = "参数描述")
    @TableField("description")
    private String description;

    @Schema(description = "值映射规则ID")
    @TableField("value_mapping_id")
    private Long valueMappingId;

    @Schema(description = "值映射规则（sourceValue → targetValue）")
    @TableField(exist = false)
    private Map<String, String> valueMapping;

    @Schema(description = "版本号")
    @TableField("version")
    private String version;

    @Schema(description = "状态：0-禁用，1-启用")
    @TableField("status")
    private Boolean status;

    @Schema(description = "创建人")
    @TableField(value = "created_by", fill = FieldFill.INSERT)
    private String createdBy;

    @Schema(description = "创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @Schema(description = "更新人")
    @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @Schema(description = "更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
