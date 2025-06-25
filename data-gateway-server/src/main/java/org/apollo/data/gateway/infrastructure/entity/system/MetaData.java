package org.apollo.data.gateway.infrastructure.entity.system;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 元数据
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-25
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_meta_data")
@ApiModel(value = "MetaData对象", description = "元数据")
public class MetaData implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("模型类型")
    @TableField("type")
    private String type;

    @ApiModelProperty("模型编码")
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
    @TableField("updated_by")
    private String updatedBy;

    @ApiModelProperty("更新时间")
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
