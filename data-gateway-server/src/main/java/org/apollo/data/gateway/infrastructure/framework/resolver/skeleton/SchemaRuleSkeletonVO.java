package org.apollo.data.gateway.infrastructure.framework.resolver.skeleton;

import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleKindEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleSkeletonTypeEnum;

import java.util.List;

/** 一个模板类型及其可配置字段。字段列表的顺序也是管理端的展示顺序。 */
public record SchemaRuleSkeletonVO(SchemaRuleKindEnum schemaKind, SchemaRuleSkeletonTypeEnum skeletonType,
                                   String label, String description, List<Field> fields) {

    /** 字段清单的列沿用普通字段控件，调用方参数的候选取自入站协议。 */
    public record Field(String name, String label, boolean required, String component, List<Option> options,
                        Object defaultValue, List<String> suggestions, String pattern, String help,
                        List<Field> columns, List<String> requestParamNames) {
    }

    public record Option(String label, String value) {
    }
}
