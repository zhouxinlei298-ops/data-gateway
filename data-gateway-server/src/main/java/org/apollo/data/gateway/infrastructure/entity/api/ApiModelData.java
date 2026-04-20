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

/**
 * <p>
 * API模型数据
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_api_model_data")
@Schema(description = "API模型数据")
public class ApiModelData implements Serializable {

    private static final long serialVersionUID = 7249447366636127044L;
    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "API模型ID")
    @TableField("model_id")
    private Long modelId;

    @Schema(description = "标签")
    @TableField("tags")
    private String tags;

    @Schema(description = "数据类型：request-请求参数，response-响应参数")
    @TableField("data_type")
    @EchoField(ref = "dataTypeName", api = EchoConstant.DICT_BEAN_NAME, dictType = "modelDataType")
    private String dataType;

    @Schema(description = "数据类型名称")
    @TableField(exist = false)
    private String dataTypeName;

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

    @Schema(description = "默认值")
    @TableField("default_value")
    private String defaultValue;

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

    @Schema(description = "最小值")
    @TableField("minimum")
    private BigDecimal minimum;

    @Schema(description = "最小长度")
    @TableField("min_length")
    private Integer minLength;

    @Schema(description = "最大值")
    @TableField("maximum")
    private BigDecimal maximum;

    @Schema(description = "最大长度")
    @TableField("max_length")
    private Integer maxLength;

    @Schema(description = "枚举值（JSON数组）")
    @TableField("enum_values")
    private String enumValues;

    @Schema(description = "版本号")
    @TableField("version")
    private String version;

    @Schema(description = "状态：1-启用，2-停用，3-已删除")
    @TableField("status")
    private Boolean status;

    @Schema(description = "创建人")
    @TableField(value = "created_by", fill = FieldFill.INSERT)
    private String createdBy;

    @Schema(description = "创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @Schema(description = "更新人")
    @TableField("updated_by")
    private String updatedBy;

    @Schema(description = "更新时间")
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
