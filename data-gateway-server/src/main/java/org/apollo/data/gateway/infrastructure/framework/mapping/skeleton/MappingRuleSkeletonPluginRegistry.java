package org.apollo.data.gateway.infrastructure.framework.mapping.skeleton;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleSkeletonVO;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleConfig;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleType;
import org.apollo.data.gateway.infrastructure.framework.mapping.ParamSpec;
import org.apollo.data.gateway.infrastructure.framework.mapping.RuleConfigSpec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.lang.reflect.Modifier;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 映射规则骨架插件注册表。
 */
@Component
public class MappingRuleSkeletonPluginRegistry {

    private final List<MappingRuleSkeletonPlugin> plugins;

    public MappingRuleSkeletonPluginRegistry() {
        this(List.of(
                new DefaultRuleSkeletonPlugin(),
                new ConditionRuleSkeletonPlugin(),
                new ComposeRuleSkeletonPlugin(),
                new TypeConversionRuleSkeletonPlugin()));
    }

    @Autowired
    public MappingRuleSkeletonPluginRegistry(List<MappingRuleSkeletonPlugin> plugins) {
        validatePlugins(plugins);
        this.plugins = plugins.stream()
                .sorted(Comparator.comparingInt(plugin -> plugin.ruleType().ordinal()))
                .toList();
    }

    public List<MappingRuleSkeletonVO> listSkeletons() {
        return plugins.stream()
                .map(MappingRuleSkeletonPlugin::skeleton)
                .toList();
    }

    public Map<String, RuleConfigSpec> ruleConfigSpecs() {
        Map<String, RuleConfigSpec> specs = new LinkedHashMap<>();
        for (MappingRuleSkeletonPlugin plugin : plugins) {
            specs.putAll(plugin.ruleConfigSpecs());
        }
        return specs;
    }

    public Map<String, ParamSpec> paramSpecs() {
        Map<String, ParamSpec> specs = new LinkedHashMap<>();
        for (MappingRuleSkeletonPlugin plugin : plugins) {
            specs.putAll(plugin.paramSpecs());
        }
        return specs;
    }

    public boolean isTemplateParamResolved(String name, MappingRuleConfig ruleConfig) {
        return plugins.stream()
                .filter(plugin -> plugin.supportsTemplateParam(name))
                .findFirst()
                .map(plugin -> plugin.isTemplateParamResolved(name, ruleConfig))
                .orElse(true);
    }

    public List<String> defaultTemplateParamNames(MappingRuleType ruleType, JsonNode ruleNode) {
        return plugins.stream()
                .filter(plugin -> plugin.ruleType() == ruleType)
                .findFirst()
                .map(plugin -> plugin.defaultTemplateParamNames(ruleNode))
                .orElse(List.of());
    }

    public Optional<String> typeField(MappingRuleType ruleType) {
        return plugins.stream()
                .filter(plugin -> plugin.ruleType() == ruleType)
                .findFirst()
                .map(MappingRuleSkeletonPlugin::skeleton)
                .map(MappingRuleSkeletonVO::getTypeField);
    }

    public void mergeTemplateRule(MappingRuleType ruleType,
                                  MappingRuleConfig bindingRuleConfig,
                                  MappingRuleConfig templateRuleConfig,
                                  RuleTemplateBindingContext context) {
        plugins.stream()
                .filter(plugin -> plugin.ruleType() == ruleType)
                .findFirst()
                .ifPresent(plugin -> plugin.mergeTemplateRule(bindingRuleConfig, templateRuleConfig, context));
    }

    public void parseRuleConfig(MappingRuleType ruleType,
                                JsonNode ruleNode,
                                ObjectMapper objectMapper,
                                MappingRuleConfig ruleConfig) throws Exception {
        plugin(ruleType).parseRuleConfig(ruleNode, objectMapper, ruleConfig);
    }

    public boolean hasRuleConfig(MappingRuleType ruleType, MappingRuleConfig ruleConfig) {
        return plugin(ruleType).hasRuleConfig(ruleConfig);
    }

    public void mergeRuleConfig(MappingRuleType ruleType,
                                MappingRuleConfig targetRuleConfig,
                                MappingRuleConfig sourceRuleConfig) {
        plugin(ruleType).mergeRuleConfig(targetRuleConfig, sourceRuleConfig);
    }

    public List<MappingRuleType> ruleTypes() {
        return plugins.stream()
                .map(MappingRuleSkeletonPlugin::ruleType)
                .toList();
    }

    public Optional<Class<?>> ruleClass(MappingRuleType ruleType) {
        return plugins.stream()
                .filter(plugin -> plugin.ruleType() == ruleType)
                .findFirst()
                .map(MappingRuleSkeletonPlugin::ruleClass);
    }

    private MappingRuleSkeletonPlugin plugin(MappingRuleType ruleType) {
        return plugins.stream()
                .filter(item -> item.ruleType() == ruleType)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("不支持的映射规则类型：" + ruleType.name()));
    }

    private static void validatePlugins(List<MappingRuleSkeletonPlugin> plugins) {
        Map<MappingRuleType, Long> counts = plugins.stream()
                .collect(Collectors.groupingBy(
                        MappingRuleSkeletonPlugin::ruleType,
                        LinkedHashMap::new,
                        Collectors.counting()));
        List<MappingRuleType> duplicates = counts.entrySet().stream()
                .filter(entry -> entry.getValue() > 1)
                .map(Map.Entry::getKey)
                .toList();
        if (!duplicates.isEmpty()) {
            throw new IllegalArgumentException("映射规则骨架插件重复：" + duplicates);
        }

        Map<String, Long> ruleClassCounts = plugins.stream()
                .collect(Collectors.groupingBy(
                        plugin -> plugin.ruleClass().getName(),
                        LinkedHashMap::new,
                        Collectors.counting()));
        List<String> duplicateRuleClasses = ruleClassCounts.entrySet().stream()
                .filter(entry -> entry.getValue() > 1)
                .map(Map.Entry::getKey)
                .toList();
        if (!duplicateRuleClasses.isEmpty()) {
            throw new IllegalArgumentException("映射规则骨架规则类重复：" + duplicateRuleClasses);
        }

        Set<MappingRuleType> missing = EnumSet.allOf(MappingRuleType.class);
        missing.removeAll(counts.keySet());
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException("映射规则骨架插件缺失：" + missing);
        }

        for (MappingRuleSkeletonPlugin plugin : plugins) {
            validateRuleFieldContract(plugin);
        }
    }

    private static void validateRuleFieldContract(MappingRuleSkeletonPlugin plugin) {
        Set<String> ruleFields = ruleFields(plugin.ruleClass());
        Set<String> actualFields = actualInstanceFields(plugin.ruleClass());
        if (!ruleFields.equals(actualFields)) {
            throw new IllegalArgumentException("映射规则字段契约不一致：" + plugin.ruleClass().getName()
                    + " Fields=" + ruleFields + " actualFields=" + actualFields);
        }

        Set<String> skeletonFields = skeletonRuleFields(plugin.skeleton());
        validateKnownRuleFields(plugin, "规则骨架字段", skeletonFields, ruleFields);

        for (RuleConfigSpec spec : plugin.ruleConfigSpecs().values()) {
            validateKnownRuleFields(plugin, "规则配置允许字段", spec.allowedFields(), ruleFields);
            validateKnownRuleFields(plugin, "规则配置必填字段", spec.requiredFields(), ruleFields);
        }
    }

    private static Set<String> ruleFields(Class<?> ruleClass) {
        Class<?> fieldsClass = fieldsClass(ruleClass);
        Set<String> names = new LinkedHashSet<>();
        for (java.lang.reflect.Field field : fieldsClass.getDeclaredFields()) {
            int modifiers = field.getModifiers();
            if (field.getType() != String.class || !Modifier.isStatic(modifiers)) {
                continue;
            }
            try {
                names.add((String) field.get(null));
            } catch (IllegalAccessException ex) {
                throw new IllegalStateException("读取规则字段常量失败：" + ruleClass.getName(), ex);
            }
        }
        return names;
    }

    private static Class<?> fieldsClass(Class<?> ruleClass) {
        for (Class<?> nestedClass : ruleClass.getDeclaredClasses()) {
            if (nestedClass.getSimpleName().equals("Fields")) {
                return nestedClass;
            }
        }
        throw new IllegalArgumentException("映射规则缺少 Fields 字段契约：" + ruleClass.getName());
    }

    private static Set<String> actualInstanceFields(Class<?> ruleClass) {
        Set<String> names = new LinkedHashSet<>();
        for (java.lang.reflect.Field field : ruleClass.getDeclaredFields()) {
            if (field.isSynthetic() || Modifier.isStatic(field.getModifiers())) {
                continue;
            }
            names.add(field.getName());
        }
        return names;
    }

    private static Set<String> skeletonRuleFields(MappingRuleSkeletonVO skeleton) {
        Set<String> fields = new LinkedHashSet<>();
        if (skeleton.getTypeField() != null) {
            fields.add(skeleton.getTypeField());
        }
        if (skeleton.getSubtypes() == null) {
            return fields;
        }
        for (MappingRuleSkeletonVO.Subtype subtype : skeleton.getSubtypes()) {
            if (subtype.getFields() == null) {
                continue;
            }
            for (MappingRuleSkeletonVO.Field field : subtype.getFields()) {
                if (field.getName() != null) {
                    fields.add(field.getName());
                }
            }
        }
        return fields;
    }

    private static void validateKnownRuleFields(MappingRuleSkeletonPlugin plugin,
                                                String scope,
                                                Set<String> fields,
                                                Set<String> knownRuleFields) {
        Set<String> unknownFields = fields.stream()
                .filter(field -> !knownRuleFields.contains(field))
                .filter(field -> !RuleTemplateBindingParams.SOURCE_FIELD_PATH.equals(field))
                .filter(field -> !RuleTemplateBindingParams.SOURCE_FIELD_PATHS.equals(field))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (!unknownFields.isEmpty()) {
            throw new IllegalArgumentException(scope + "未在规则类 Fields 中声明："
                    + plugin.ruleType().name() + "/" + plugin.ruleClass().getName() + " " + unknownFields);
        }
    }
}
