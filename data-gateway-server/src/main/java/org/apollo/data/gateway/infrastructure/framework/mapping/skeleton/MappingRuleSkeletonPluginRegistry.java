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

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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

    private MappingRuleSkeletonPlugin plugin(MappingRuleType ruleType) {
        return plugins.stream()
                .filter(item -> item.ruleType() == ruleType)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("不支持的映射规则类型：" + ruleType.name()));
    }
}
