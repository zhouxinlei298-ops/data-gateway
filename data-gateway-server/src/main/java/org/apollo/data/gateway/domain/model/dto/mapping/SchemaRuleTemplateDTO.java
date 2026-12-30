package org.apollo.data.gateway.domain.model.dto.mapping;

import java.io.Serializable;
import java.time.LocalDateTime;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.format.annotation.DateTimeFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.ToString;
import lombok.experimental.Accessors;

/**
 * <p>
 * 结构规则模板DTO对象
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-12-30 15:15:27
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "结构规则模板DTO对象")
public class SchemaRuleTemplateDTO implements Serializable {


    private static final long serialVersionUID = 1L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "模板编码：KIND.SUBTYPE.BIZ，全局唯一")
    private String templateCode;

    @Schema(description = "模板名称，全局唯一")
    private String templateName;

    @Schema(description = "骨架：REQUEST_DATA、RESPONSE_RESULT、RESPONSE_DATA、TARGET_PARAM_RULE，共 4 条")
    private String schemaKind;

    @Schema(description = "模板类型，由服务端骨架声明，共 7 种")
    private String skeletonType;

    @Schema(description = "规约方名称，由配置人员直接填写；空表示通用")
    private String vendorName;

    @Schema(description = "适用资源角色，逗号分隔：SOURCE,TARGET；空表示不限")
    private String applicableRoles;

    @Schema(description = "适用资源形式，逗号分隔：http；空表示不限")
    private String applicableRpcTypes;

    @Schema(description = "槽位取值")
    private String skeletonConfig;

    @Schema(description = "按骨架渲染出的结构规则 JSON，只读派生")
    private String definition;

    @Schema(description = "definition 的 SHA-256")
    private String definitionHash;

    @Schema(description = "复制来源的模板编码")
    private String derivedFromCode;

    @Schema(description = "内置模板：1 不可编辑、不可停用")
    private Boolean builtin;

    @Schema(description = "版本号，每次修改加一，仅用于展示", example = "1")
    private Integer version;

    @Schema(description = "排序", example = "1")
    private Integer sort;

    @Schema(description = "状态：0-禁用，1-启用")
    private Boolean status;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "关键字：按模板编码或名称模糊查询")
    private String keyword;

    @Schema(description = "创建人")
    private String createdBy;

    @Schema(description = "创建时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createdAt;

    @Schema(description = "更新人")
    private String updatedBy;

    @Schema(description = "更新时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updatedAt;




}
