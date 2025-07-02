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
 * API模型
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_api_model")
@ApiModel(value = "ApiModel对象", description = "API模型")
public class ApiModelInfo implements Serializable {

    private static final long serialVersionUID = -785919702569039836L;
    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("模型类型")
    @TableField("type")
    @EchoField(target = "typeName", api = EchoConstant.DICT_BEAN_NAME, dictType = "applicationType")
    private String type;

    @ApiModelProperty("模型类型名称")
    @TableField(exist = false)
    private String typeName;

    @ApiModelProperty("API模型编码")
    @TableField("code")
    private String code;

    @ApiModelProperty("模型名称")
    @TableField("name")
    private String name;

    @ApiModelProperty("模型描述")
    @TableField("description")
    private String description;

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
    @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @ApiModelProperty("更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
