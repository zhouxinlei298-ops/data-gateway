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
 * <p>
 * 映射规则骨架插件注册表。
 * 负责聚合每类 {@link MappingRuleType} 的骨架插件，并在启动时校验规则类字段契约，
 * 确保骨架字段、配置字段和规则类 {@code Fields} 声明保持一致。
 * </p>
 * @author zhouxinlei
 * @since 2026-06-14 11:08:15
 * @version 1.0
 */
@Component
public class MappingRuleSkeletonPluginRegistry {

    private final List<MappingRuleSkeletonPlugin<?>> plugins;

    /**
     * 创建包含内置规则骨架插件的注册表，主要用于单元测试或非 Spring 场景。
     */
    public MappingRuleSkeletonPluginRegistry() {
        this(List.of(
                new DefaultRuleSkeletonPlugin(),
                new ConditionRuleSkeletonPlugin(),
                new ComposeRuleSkeletonPlugin(),
                new TypeConversionRuleSkeletonPlugin()));
    }

    /**
     * 创建规则骨架插件注册表。
     *
     * @param plugins Spring 注入的规则骨架插件列表，每个 {@link MappingRuleType} 必须且只能有一个插件
     * @throws IllegalArgumentException 当插件重复、缺失或规则类字段契约不一致时抛出
     */
    @Autowired
    public MappingRuleSkeletonPluginRegistry(List<MappingRuleSkeletonPlugin<?>> plugins) {
        validatePlugins(plugins);
        this.plugins = plugins.stream()
                .sorted(Comparator.comparingInt(plugin -> plugin.ruleType().ordinal()))
                .toList();
    }

    /**
     * 返回前端可渲染的规则骨架列表。
     *
     * @return 按规则类型顺序排列的骨架描述
     */
    public List<MappingRuleSkeletonVO> listSkeletons() {
        return plugins.stream()
                .map(MappingRuleSkeletonPlugin::skeleton)
                .toList();
    }

    /**
     * 汇总所有规则类型和子类型的配置字段约束。
     *
     * @return key 为 {@code ruleType:subtype} 的规则配置规格
     */
    public Map<String, RuleConfigSpec> ruleConfigSpecs() {
        Map<String, RuleConfigSpec> specs = new LinkedHashMap<>();
        for (MappingRuleSkeletonPlugin<?> plugin : plugins) {
            specs.putAll(plugin.ruleConfigSpecs());
        }
        return specs;
    }

    /**
     * 汇总模板参数的输入规格。
     *
     * @return key 为模板参数名的参数规格
     */
    public Map<String, ParamSpec> paramSpecs() {
        Map<String, ParamSpec> specs = new LinkedHashMap<>();
        for (MappingRuleSkeletonPlugin<?> plugin : plugins) {
            specs.putAll(plugin.paramSpecs());
        }
        return specs;
    }

    /**
     * 判断指定模板参数是否已经在规则配置中被绑定。
     *
     * @param name       模板参数名
     * @param ruleConfig 当前规则配置
     * @return 未声明的参数默认视为已解析；声明过的参数委托给对应骨架插件判断
     */
    public boolean isTemplateParamResolved(String name, MappingRuleConfig ruleConfig) {
        return plugins.stream()
                .filter(plugin -> plugin.supportsTemplateParam(name))
                .findFirst()
                .map(plugin -> plugin.isTemplateParamResolved(name, ruleConfig))
                .orElse(true);
    }

    /**
     * 根据规则 JSON 推导默认需要暴露给绑定方填写的模板参数。
     *
     * @param ruleType 规则类型
     * @param ruleNode 规则配置 JSON
     * @return 默认模板参数名列表
     */
    public List<String> defaultTemplateParamNames(MappingRuleType ruleType, JsonNode ruleNode) {
        return plugins.stream()
                .filter(plugin -> plugin.ruleType() == ruleType)
                .findFirst()
                .map(plugin -> plugin.defaultTemplateParamNames(ruleNode))
                .orElse(List.of());
    }

    /**
     * 查询规则骨架中用于区分子类型的字段名。
     *
     * @param ruleType 规则类型
     * @return 子类型字段名；规则类型不存在时为空
     */
    public Optional<String> typeField(MappingRuleType ruleType) {
        return plugins.stream()
                .filter(plugin -> plugin.ruleType() == ruleType)
                .findFirst()
                .map(MappingRuleSkeletonPlugin::skeleton)
                .map(MappingRuleSkeletonVO::getTypeField);
    }

    /**
     * 将模板规则和绑定规则合并成最终规则配置。
     *
     * @param ruleType           规则类型
     * @param bindingRuleConfig  绑定端提供的参数配置
     * @param templateRuleConfig 模板中的规则配置
     * @param context            模板绑定上下文
     */
    public void mergeTemplateRule(MappingRuleType ruleType,
                                  MappingRuleConfig bindingRuleConfig,
                                  MappingRuleConfig templateRuleConfig,
                                  RuleTemplateBindingContext context) {
        plugins.stream()
                .filter(plugin -> plugin.ruleType() == ruleType)
                .findFirst()
                .ifPresent(plugin -> plugin.mergeTemplateRule(bindingRuleConfig, templateRuleConfig, context));
    }

    /**
     * 解析指定规则类型的 JSON 配置，并写入聚合规则配置对象。
     *
     * @param ruleType     规则类型
     * @param ruleNode     规则配置 JSON
     * @param objectMapper Jackson 转换器
     * @param ruleConfig   待写入的聚合规则配置
     * @throws Exception 当 JSON 无法转换为规则对象时抛出
     */
    public void parseRuleConfig(MappingRuleType ruleType,
                                JsonNode ruleNode,
                                ObjectMapper objectMapper,
                                MappingRuleConfig ruleConfig) throws Exception {
        plugin(ruleType).parseRuleConfig(ruleNode, objectMapper, ruleConfig);
    }

    /**
     * 判断聚合规则配置中是否已经包含指定规则类型的配置。
     *
     * @param ruleType   规则类型
     * @param ruleConfig 聚合规则配置
     * @return 已存在对应规则配置时返回 true
     */
    public boolean hasRuleConfig(MappingRuleType ruleType, MappingRuleConfig ruleConfig) {
        return plugin(ruleType).hasRuleConfig(ruleConfig);
    }

    /**
     * 将源规则配置中指定类型的配置合并到目标规则配置。
     *
     * @param ruleType         规则类型
     * @param targetRuleConfig 目标规则配置
     * @param sourceRuleConfig 源规则配置
     */
    public void mergeRuleConfig(MappingRuleType ruleType,
                                MappingRuleConfig targetRuleConfig,
                                MappingRuleConfig sourceRuleConfig) {
        plugin(ruleType).mergeRuleConfig(targetRuleConfig, sourceRuleConfig);
    }

    /**
     * 返回当前注册表支持的规则类型。
     *
     * @return 按枚举顺序排列的规则类型列表
     */
    public List<MappingRuleType> ruleTypes() {
        return plugins.stream()
                .map(MappingRuleSkeletonPlugin::ruleType)
                .toList();
    }

    /**
     * 查询规则类型对应的不可变规则类。
     *
     * @param ruleType 规则类型
     * @return 规则类；规则类型不存在时为空
     */
    public Optional<Class<?>> ruleClass(MappingRuleType ruleType) {
        return plugins.stream()
                .filter(plugin -> plugin.ruleType() == ruleType)
                .findFirst()
                .map(MappingRuleSkeletonPlugin::ruleClass);
    }

    private MappingRuleSkeletonPlugin<?> plugin(MappingRuleType ruleType) {
        return plugins.stream()
                .filter(item -> item.ruleType() == ruleType)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("不支持的映射规则类型：" + ruleType.name()));
    }

    private static void validatePlugins(List<MappingRuleSkeletonPlugin<?>> plugins) {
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

        for (MappingRuleSkeletonPlugin<?> plugin : plugins) {
            validateRuleFieldContract(plugin);
        }
    }

    private static void validateRuleFieldContract(MappingRuleSkeletonPlugin<?> plugin) {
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
        validateKnownRuleFields(plugin, "规则模板参数字段", plugin.paramSpecs().keySet(), ruleFields);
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

    private static void validateKnownRuleFields(MappingRuleSkeletonPlugin<?> plugin,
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
