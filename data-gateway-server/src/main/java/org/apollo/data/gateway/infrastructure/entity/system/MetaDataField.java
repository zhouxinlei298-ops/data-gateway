package org.apollo.data.gateway.infrastructure.entity.system;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 元数据字段
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-25
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_meta_data_field")
@ApiModel(value = "MetaDataField对象", description = "元数据字段")
public class MetaDataField implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("模型编码")
    @TableField("model_id")
    private String modelId;

    @ApiModelProperty("标签")
    @TableField("tags")
    private String tags;

    @ApiModelProperty("字段编码")
    @TableField("field_code")
    private String fieldCode;

    @ApiModelProperty("字段名称")
    @TableField("field_name")
    private String fieldName;

    @ApiModelProperty("字段类型：STRING、NUMBER、BOOLEAN、ARRAY、OBJECT等")
    @TableField("field_type")
    private String fieldType;

    @ApiModelProperty("字段路径（JSONPath格式）")
    @TableField("field_path")
    private String fieldPath;

    @ApiModelProperty("默认值")
    @TableField("default_value")
    private String defaultValue;

    @ApiModelProperty("数据格式：date、date-time、email等")
    @TableField("data_format")
    private String dataFormat;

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
