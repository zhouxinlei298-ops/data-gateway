package org.apollo.data.gateway.infrastructure.entity.system;

import io.swagger.v3.oas.annotations.media.Schema;

import com.baomidou.mybatisplus.annotation.*;


import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 数据词典
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_dict")
@Schema(description = "数据词典")
public class Dict implements Serializable {

    private static final long serialVersionUID = 7182438473285243750L;
    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "父级id")
    @TableField("parent_id")
    private String parentId;

    @Schema(description = "数据类别")
    @TableField("data_type")
    private String dataType;

    @Schema(description = "数据标签，多个标签，\"|\"分割")
    @TableField("data_tags")
    private String dataTags;

    @Schema(description = "数据编码")
    @TableField("data_code")
    private String dataCode;

    @Schema(description = "数据名称")
    @TableField("data_name")
    private String dataName;

    @Schema(description = "数据值")
    @TableField("data_value")
    private String dataValue;

    @Schema(description = "通用标准代码")
    @TableField("universal_standard_code")
    private String universalStandardCode;

    @Schema(description = "备注")
    @TableField("remark")
    private String remark;

    @Schema(description = "排序")
    @TableField("sort")
    private Integer sort;

    @Schema(description = "状态（0：禁用，1：启用）")
    @TableField("status")
    private Boolean status;

    @Schema(description = "删除状态（0：未删除，1：删除）")
    @TableField("is_delete")
    @TableLogic
    private Boolean isDelete;

    @Schema(description = "创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @Schema(description = "创建人")
    @TableField(value = "created_by", fill = FieldFill.INSERT)
    private String createdBy;

    @Schema(description = "更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @Schema(description = "更新人")
    @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;
}
