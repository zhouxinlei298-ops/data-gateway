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
 * <p>
 * 模板字段合成插件。
 * 仅支持 ${fieldName} 占位符替换，不执行表达式。
 * </p>
 * @author zhouxinlei
 * @since 2026-06-14 11:08:15
 * @version 1.0
 */
@Component
public class TemplateValueComposerPlugin implements ValueComposerPlugin {

    private final MappingValueReader valueReader;

    /**
     * 创建使用默认源值读取器的模板合成插件。
     */
    public TemplateValueComposerPlugin() {
        this(new MappingValueReader());
    }

    /**
     * 创建模板合成插件。
     *
     * @param valueReader 源字段值读取器
     */
    public TemplateValueComposerPlugin(MappingValueReader valueReader) {
        this.valueReader = valueReader;
    }

    /**
     * 判断该插件是否支持指定合成规则。
     *
     * @param rule 合成规则
     * @return 合成类型为 TEMPLATE 时返回 true
     */
    @Override
    public boolean supports(ComposeRule rule) {
        return rule != null && rule.getType() == ComposeRuleType.TEMPLATE;
    }

    /**
     * 读取规则声明的源字段并渲染模板。
     *
     * @param context 当前映射执行上下文
     * @param step    当前目标字段的编译后映射步骤
     * @return 渲染后的字符串；源值包含数组时返回逐项渲染的字符串列表
     */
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
