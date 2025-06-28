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
import java.time.LocalDateTime;

/**
 * <p>
 * API响应字段定义
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_api_response_field")
@ApiModel(value = "ApiResponseField对象", description = "API响应字段定义")
public class ApiResponseField implements Serializable {

    private static final long serialVersionUID = 6790322731393425138L;
    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @ApiModelProperty("关联API ID")
    @TableField("api_id")
    private Long apiId;

    @ApiModelProperty("关联API模型数据ID")
    @TableField("model_data_id")
    private Long modelDataId;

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

    @ApiModelProperty("数据格式：date、date-time、email等")
    @TableField("data_format")
    @EchoField(target = "dataFormatName", api = EchoConstant.DICT_BEAN_NAME, dictType = "fieldDataFormat")
    private String dataFormat;

    @ApiModelProperty("数据格式名称")
    @TableField(exist = false)
    private String dataFormatName;

    @ApiModelProperty("字段描述")
    @TableField("description")
    private String description;

    @ApiModelProperty("是否必填")
    @TableField("required")
    private Boolean required;

    @ApiModelProperty("默认值")
    @TableField("default_value")
    private String defaultValue;

    @ApiModelProperty("版本号")
    @TableField("version")
    private String version;

    @ApiModelProperty("状态：0-禁用，1-启用")
    @TableField("status")
    private Boolean status;

    @ApiModelProperty("创建人")
    @TableField(value = "created_by", fill = FieldFill.INSERT)
    private String createdBy;

    @ApiModelProperty("创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @ApiModelProperty("更新人")
    @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @ApiModelProperty("更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
