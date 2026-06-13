package org.apollo.data.gateway.domain.model.vo.mapping;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 映射规则骨架 VO。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@Schema(description = "映射规则骨架VO")
public class MappingRuleSkeletonVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 8562196240686082178L;

    @Schema(description = "规则类型")
    private String ruleType;

    @Schema(description = "类型字段名，由服务端规则骨架声明")
    private String typeField;

    @Schema(description = "类型字段标签")
    private String typeLabel;

    @Schema(description = "规则子类型")
    private List<Subtype> subtypes;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Accessors(chain = true)
    @Schema(description = "规则骨架子类型")
    public static class Subtype implements Serializable {

        @Serial
        private static final long serialVersionUID = -4329706295070237851L;

        @Schema(description = "子类型值")
        private String value;

        @Schema(description = "子类型标签")
        private String label;

        @Schema(description = "子类型说明")
        private String description;

        @Schema(description = "子类型字段")
        private List<Field> fields;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Accessors(chain = true)
    @Schema(description = "规则骨架字段")
    public static class Field implements Serializable {

        @Serial
        private static final long serialVersionUID = 2661254198710130267L;

        @Schema(description = "字段名，由服务端规则骨架声明；字段占位符对应模板参数规格")
        private String name;

        @Schema(description = "字段标签")
        private String label;

        @Schema(description = "前端组件类型，可选值由 MappingRuleSkeletonComponent 约束")
        private String component;

        @Schema(description = "占位模板")
        private String placeholder;

        @Schema(description = "帮助说明")
        private String help;

        @Schema(description = "选项")
        private List<Option> options;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Accessors(chain = true)
    @Schema(description = "规则骨架选项")
    public static class Option implements Serializable {

        @Serial
        private static final long serialVersionUID = 6176150626357488601L;

        @Schema(description = "选项标签")
        private String label;

        @Schema(description = "选项值")
        private String value;
    }
}
