package org.apollo.data.gateway.infrastructure.entity.mapping;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;


/**
 * <p>
 * 结构规则模板
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-12-30 15:15:27
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_schema_rule_template")
@Schema(description = "结构规则模板")
public class SchemaRuleTemplate implements Serializable {


    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID", example = "1")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "模板编码：KIND.SUBTYPE.BIZ，全局唯一")
    @TableField("template_code")
    private String templateCode;

    @Schema(description = "模板名称，全局唯一")
    @TableField("template_name")
    private String templateName;

    @Schema(description = "骨架：REQUEST_DATA、RESPONSE_RESULT、RESPONSE_DATA、TARGET_PARAM_RULE，共 4 条")
    @TableField("schema_kind")
    private String schemaKind;

    @Schema(description = "模板类型，由服务端骨架声明，共 7 种")
    @TableField("skeleton_type")
    private String skeletonType;

    @Schema(description = "规约方名称，由配置人员直接填写；空表示通用")
    @TableField("vendor_name")
    private String vendorName;

    @Schema(description = "适用资源角色，逗号分隔：SOURCE,TARGET；空表示不限")
    @TableField("applicable_roles")
    private String applicableRoles;

    @Schema(description = "适用资源形式，逗号分隔：http；空表示不限")
    @TableField("applicable_rpc_types")
    private String applicableRpcTypes;

    @Schema(description = "槽位取值")
    @TableField("skeleton_config")
    private String skeletonConfig;

    @Schema(description = "按骨架渲染出的结构规则 JSON，只读派生")
    @TableField("definition")
    private String definition;

    @Schema(description = "definition 的 SHA-256")
    @TableField("definition_hash")
    private String definitionHash;

    @Schema(description = "复制来源的模板编码")
    @TableField("derived_from_code")
    private String derivedFromCode;

    @Schema(description = "内置模板：1 不可编辑、不可停用")
    @TableField("builtin")
    private Boolean builtin;

    @Schema(description = "版本号，每次修改加一，仅用于展示", example = "1")
    @TableField("version")
    private Integer version;

    @Schema(description = "排序", example = "1")
    @TableField("sort")
    private Integer sort;

    @Schema(description = "状态：0-禁用，1-启用")
    @TableField("status")
    private Boolean status;

    @Schema(description = "备注")
    @TableField("remark")
    private String remark;

    @Schema(description = "创建人")
    @TableField(value = "created_by", fill = FieldFill.INSERT)
    private String createdBy;

    @Schema(description = "创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createdAt;

    @Schema(description = "更新人")
    @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @Schema(description = "更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updatedAt;


}
