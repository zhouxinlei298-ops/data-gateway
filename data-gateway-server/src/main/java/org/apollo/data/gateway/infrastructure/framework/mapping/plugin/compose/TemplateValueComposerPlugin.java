package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.compose;

import org.apollo.data.gateway.infrastructure.framework.mapping.ComposeRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.ComposeRuleType;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingValueReader;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 模板字段合成插件。
 * <p>
 * 仅支持 ${fieldName} 占位符替换，不执行表达式。
 */
@Component
public class TemplateValueComposerPlugin implements ValueComposerPlugin {

    private final MappingValueReader valueReader;

    public TemplateValueComposerPlugin() {
        this(new MappingValueReader());
    }

    public TemplateValueComposerPlugin(MappingValueReader valueReader) {
        this.valueReader = valueReader;
    }

    @Override
    public boolean supports(ComposeRule rule) {
        return rule != null && rule.getType() == ComposeRuleType.TEMPLATE;
    }

    @Override
    public Object compose(MappingExecutionContext context, MappingFieldStep step) {
        Map<String, Object> sourceValues = readSourceValues(context, step);
        if (sourceValues.values().stream().anyMatch(List.class::isInstance)) {
            return composeList(step.getComposeRule().getTemplate(), sourceValues);
        }
        return renderTemplate(step.getComposeRule().getTemplate(), sourceValues);
    }

    private Map<String, Object> readSourceValues(MappingExecutionContext context, MappingFieldStep step) {
        Map<String, Object> values = new HashMap<>();
        if (step.getComposeRule().getSourceFieldPaths() == null || step.getComposeRule().getSourceFieldPaths().isEmpty()) {
            return values;
        }
        for (String sourceFieldPath : step.getComposeRule().getSourceFieldPaths()) {
            values.put(resolveVariableName(sourceFieldPath), valueReader.readSourceValue(context, sourceFieldPath));
        }
        return values;
    }

    private List<String> composeList(String template, Map<String, Object> sourceValues) {
        int size = sourceValues.values().stream()
                .filter(List.class::isInstance)
                .map(List.class::cast)
                .mapToInt(List::size)
                .max()
                .orElse(0);
        return java.util.stream.IntStream.range(0, size)
                .mapToObj(index -> renderTemplate(template, valuesAt(sourceValues, index)))
                .toList();
    }

    private Map<String, Object> valuesAt(Map<String, Object> sourceValues, int index) {
        Map<String, Object> values = new HashMap<>();
        for (Map.Entry<String, Object> entry : sourceValues.entrySet()) {
            Object value = entry.getValue();
            if (value instanceof List<?> list) {
                values.put(entry.getKey(), index < list.size() ? list.get(index) : null);
            } else {
                values.put(entry.getKey(), value);
            }
        }
        return values;
    }

    private String renderTemplate(String template, Map<String, Object> sourceValues) {
        String rendered = template == null ? "" : template;
        for (Map.Entry<String, Object> entry : sourceValues.entrySet()) {
            rendered = rendered.replace("${" + entry.getKey() + "}", entry.getValue() == null ? "" : String.valueOf(entry.getValue()));
        }
        return rendered;
    }

    private String resolveVariableName(String sourceFieldPath) {
        if (sourceFieldPath == null || sourceFieldPath.isBlank()) {
            return "";
        }
        String[] parts = sourceFieldPath.replaceFirst("^/", "").split("/");
        return parts[parts.length - 1];
    }
}
