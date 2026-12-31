package org.apollo.data.gateway.infrastructure.entity.api;

import com.baomidou.mybatisplus.annotation.*;
import com.github.sparkzxl.mybatis.enrich.EnrichField;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.apollo.gateway.common.constant.EchoConstant;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 模型
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_model")
@Schema(description = "模型")
public class Model implements Serializable {

    private static final long serialVersionUID = -785919702569039836L;
    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "模型类型")
    @TableField("type")
    @EnrichField(ref = "typeName", loader = EchoConstant.DICT_BEAN_NAME, dictType = "applicationType")
    private String type;

    @Schema(description = "模型类型名称")
    @TableField(exist = false)
    private String typeName;

    @Schema(description = "模型编码")
    @TableField("code")
    private String code;

    @Schema(description = "模型名称")
    @TableField("name")
    private String name;

    @Schema(description = "模型描述")
    @TableField("description")
    private String description;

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
    @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @Schema(description = "更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
