package org.apollo.data.gateway.infrastructure.framework.mapping.skeleton;

import com.fasterxml.jackson.databind.JsonNode;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleSkeletonVO;
import org.apollo.data.gateway.infrastructure.framework.mapping.ComposeRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleSkeletonComponent;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleTemplateDefaultStrategy;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleTemplateParamType;
import org.apollo.data.gateway.infrastructure.framework.mapping.ParamSpec;
import org.apollo.data.gateway.infrastructure.framework.mapping.RuleConfigSpec;
import org.apache.commons.collections4.CollectionUtils;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 * 映射规则骨架插件公共声明工具。
 * </p>
 * @author zhouxinlei
 * @since 2026-06-14 11:08:15
 * @version 1.0
 */
public abstract class AbstractMappingRuleSkeletonPlugin<T> implements MappingRuleSkeletonPlugin<T> {

    protected MappingRuleSkeletonVO.Subtype subtype(String value,
                                                    String label,
                                                    String description,
                                                    List<MappingRuleSkeletonVO.Field> fields) {
        return new MappingRuleSkeletonVO.Subtype()
                .setValue(value)
                .setLabel(label)
                .setDescription(description)
                .setFields(fields);
    }

    protected MappingRuleSkeletonVO.Field field(String name,
                                                String label,
                                                MappingRuleSkeletonComponent component,
                                                String help,
                                                List<MappingRuleSkeletonVO.Option> options) {
        return field(name, label, component, placeholder(name), help, options);
    }

    protected MappingRuleSkeletonVO.Field field(String name,
                                                String label,
                                                MappingRuleSkeletonComponent component,
                                                String placeholder,
                                                String help,
                                                List<MappingRuleSkeletonVO.Option> options) {
        return new MappingRuleSkeletonVO.Field()
                .setName(name)
                .setLabel(label)
                .setComponent(component.value())
                .setPlaceholder(placeholder)
                .setHelp(help)
                .setOptions(options);
    }

    protected void putRuleSpec(Map<String, RuleConfigSpec> specs,
                               String ruleType,
                               String subtype,
                               Collection<String> allowedFields,
                               Collection<String> requiredFields) {
        RuleConfigSpec spec = new RuleConfigSpec(ruleType, subtype,
                new LinkedHashSet<>(allowedFields), new LinkedHashSet<>(requiredFields));
        specs.put(spec.key(), spec);
    }

    protected void putRuleSpec(Map<String, RuleConfigSpec> specs,
                               MappingRuleSkeletonVO skeleton,
                               String subtype,
                               Collection<String> requiredFields) {
        LinkedHashSet<String> allowedFields = new LinkedHashSet<>();
        if (skeleton.getSubtypes() != null) {
            skeleton.getSubtypes().stream()
                    .filter(item -> subtype.equals(item.getValue()))
                    .findFirst()
                    .ifPresent(item -> {
                        if (item.getFields() != null) {
                            item.getFields().stream()
                                    .map(MappingRuleSkeletonVO.Field::getName)
                                    .filter(this::hasText)
                                    .forEach(allowedFields::add);
                        }
                    });
        }
        if (hasText(skeleton.getTypeField())) {
            allowedFields.add(skeleton.getTypeField());
        }
        putRuleSpec(specs, skeleton.getRuleType(), subtype, allowedFields, requiredFields);
    }

    protected void putParamSpec(Map<String, ParamSpec> specs,
                                String name,
                                String label,
                                MappingRuleTemplateParamType type,
                                String placeholder,
                                MappingRuleTemplateDefaultStrategy defaultStrategy,
                                List<MappingRuleSkeletonVO.Option> options) {
        specs.put(name, new ParamSpec(name, label, type, placeholder, defaultStrategy, options));
    }

    protected boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    protected String placeholder(String name) {
        return RuleTemplateBindingParams.placeholder(name);
    }

    protected MappingRuleSkeletonVO.Option option(String label, String value) {
        return new MappingRuleSkeletonVO.Option().setLabel(label).setValue(value);
    }

    protected String text(JsonNode node, String fieldName) {
        JsonNode fieldNode = node == null ? null : node.get(fieldName);
        return fieldNode == null || fieldNode.isNull() ? null : fieldNode.asText();
    }

    protected String resolveSourceFieldPathTemplate(String templateValue, String bindingValue, String sourceFieldPath) {
        if (placeholder(RuleTemplateBindingParams.SOURCE_FIELD_PATH).equals(templateValue)) {
            return firstNotBlank(bindingValue, sourceFieldPath);
        }
        return firstNotBlank(bindingValue, sourceFieldPath, templateValue);
    }

    protected List<String> resolveSourceFieldPathsTemplate(List<String> templateValues,
                                                           List<String> bindingValues,
                                                           List<String> sourceFieldPaths) {
        String placeholder = placeholder(RuleTemplateBindingParams.SOURCE_FIELD_PATHS);
        if (containsPlaceholder(templateValues, placeholder)) {
            List<String> replacementValues = firstNotEmpty(bindingValues, sourceFieldPaths);
            if (CollectionUtils.isNotEmpty(replacementValues)) {
                return replacementValues;
            }
            return templateValues.stream()
                    .filter(value -> !placeholder.equals(value))
                    .toList();
        }
        return firstNotEmpty(bindingValues, sourceFieldPaths, templateValues);
    }

    protected String resolveStringTemplate(String templateValue, String bindingValue, String placeholder) {
        if (placeholder.equals(templateValue)) {
            return bindingValue;
        }
        return templateValue;
    }

    protected Integer resolveIntegerTemplate(boolean templatePlaceholder, Integer templateValue, Integer bindingValue) {
        if (templatePlaceholder) {
            return bindingValue;
        }
        return templateValue;
    }

    protected List<String> resolveListTemplate(List<String> templateValues,
                                               List<String> bindingValues,
                                               String placeholder) {
        if (containsPlaceholder(templateValues, placeholder)) {
            return bindingValues;
        }
        return templateValues;
    }

    protected String resolveComposeTemplate(String templateValue,
                                            String bindingValue,
                                            List<String> sourceFieldPaths,
                                            String separator) {
        String resolvedTemplate = resolveStringTemplate(templateValue, bindingValue,
                placeholder(ComposeRule.Fields.TEMPLATE));
        if (hasText(resolvedTemplate)) {
            return resolvedTemplate;
        }
        if (CollectionUtils.isEmpty(sourceFieldPaths)) {
            return resolvedTemplate;
        }
        String actualSeparator = separator == null ? "" : separator;
        return sourceFieldPaths.stream()
                .map(this::resolveVariableName)
                .filter(this::hasText)
                .map(variableName -> "${" + variableName + "}")
                .collect(Collectors.joining(actualSeparator));
    }

    protected boolean containsPlaceholder(List<String> values, String placeholder) {
        return CollectionUtils.isNotEmpty(values) && values.contains(placeholder);
    }

    @SafeVarargs
    protected final List<String> firstNotEmpty(List<String>... values) {
        for (List<String> value : values) {
            if (CollectionUtils.isNotEmpty(value)) {
                return value;
            }
        }
        return null;
    }

    protected String firstNotBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    protected String resolveVariableName(String sourceFieldPath) {
        if (sourceFieldPath == null || sourceFieldPath.isBlank()) {
            return null;
        }
        String[] parts = sourceFieldPath.replaceFirst("^/", "").split("/");
        return parts[parts.length - 1];
    }

}
