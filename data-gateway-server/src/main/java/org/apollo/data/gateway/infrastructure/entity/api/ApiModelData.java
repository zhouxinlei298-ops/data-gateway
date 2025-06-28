package org.apollo.data.gateway.infrastructure.entity.api;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.apollo.data.gateway.domain.constant.EchoConstant;
import org.phoenix.annotation.echo.EchoField;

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
@ApiModel(value = "ApiModelData对象", description = "API模型数据")
public class ApiModelData implements Serializable {

    private static final long serialVersionUID = 7249447366636127044L;
    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("API模型ID")
    @TableField("model_id")
    private Long modelId;

    @ApiModelProperty("标签")
    @TableField("tags")
    private String tags;

    @ApiModelProperty(value = "数据类型：request-请求参数，response-响应参数")
    @TableField("data_type")
    @EchoField(target = "dataTypeName", api = EchoConstant.DICT_BEAN_NAME, dictType = "modelDataType")
    private String dataType;

    @ApiModelProperty(value = "数据类型名称")
    @TableField(exist = false)
    private String dataTypeName;

    @ApiModelProperty("字段编码")
    @TableField("field_code")
    private String fieldCode;

    @ApiModelProperty("字段名称")
    @TableField("field_name")
    private String fieldName;

    @ApiModelProperty("字段类型：STRING、NUMBER、BOOLEAN、ARRAY、OBJECT等")
    @TableField("field_type")
    @EchoField(target = "fieldTypeName", api = EchoConstant.DICT_BEAN_NAME, dictType = "fieldType")
    private String fieldType;

    @ApiModelProperty("字段类型名称")
    @TableField(exist = false)
    private String fieldTypeName;

    @ApiModelProperty("字段路径（JSONPath格式）")
    @TableField("field_path")
    private String fieldPath;

    @ApiModelProperty("默认值")
    @TableField("default_value")
    private String defaultValue;

    @ApiModelProperty("数据格式：date、date-time、email等")
    @TableField("data_format")
    @EchoField(target = "dataFormatName", api = EchoConstant.DICT_BEAN_NAME, dictType = "fieldDataFormat")
    private String dataFormat;

    @ApiModelProperty("数据格式名称")
    @TableField(exist = false)
    private String dataFormatName;

    @ApiModelProperty("是否必填")
    @TableField("required")
    private Boolean required;

    @ApiModelProperty("最小值")
    @TableField("minimum")
    private BigDecimal minimum;

    @ApiModelProperty("最小长度")
    @TableField("min_length")
    private Integer minLength;

    @ApiModelProperty("最大值")
    @TableField("maximum")
    private BigDecimal maximum;

    @ApiModelProperty("最大长度")
    @TableField("max_length")
    private Integer maxLength;

    @ApiModelProperty("枚举值（JSON数组）")
    @TableField("enum_values")
    private String enumValues;

    @ApiModelProperty("版本号")
    @TableField("version")
    private String version;

    @ApiModelProperty("状态：1-启用，2-停用，3-已删除")
    @TableField("status")
    private Boolean status;

    @ApiModelProperty("创建人")
    @TableField(value = "created_by", fill = FieldFill.INSERT)
    private String createdBy;

    @ApiModelProperty("创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @ApiModelProperty("更新人")
    @TableField("updated_by")
    private String updatedBy;

    @ApiModelProperty("更新时间")
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
