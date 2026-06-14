package org.apollo.data.gateway.infrastructure.framework.mapping.skeleton;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleSkeletonVO;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleConfig;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleType;
import org.apollo.data.gateway.infrastructure.framework.mapping.ParamSpec;
import org.apollo.data.gateway.infrastructure.framework.mapping.RuleConfigSpec;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 映射规则骨架插件。
 */
public interface MappingRuleSkeletonPlugin {

    MappingRuleType ruleType();

    Class<?> ruleClass();

    MappingRuleSkeletonVO skeleton();

    Map<String, RuleConfigSpec> ruleConfigSpecs();

    default Map<String, ParamSpec> paramSpecs() {
        return Collections.emptyMap();
    }

    default List<String> defaultTemplateParamNames(JsonNode ruleNode) {
        return Collections.emptyList();
    }

    default boolean supportsTemplateParam(String name) {
        return paramSpecs().containsKey(name);
    }

    default boolean isTemplateParamResolved(String name, MappingRuleConfig ruleConfig) {
        return true;
    }

    default void parseRuleConfig(JsonNode ruleNode, ObjectMapper objectMapper, MappingRuleConfig ruleConfig) throws Exception {
    }

    default boolean hasRuleConfig(MappingRuleConfig ruleConfig) {
        return false;
    }

    default void mergeRuleConfig(MappingRuleConfig targetRuleConfig, MappingRuleConfig sourceRuleConfig) {
    }

    default void mergeTemplateRule(MappingRuleConfig bindingRuleConfig,
                                   MappingRuleConfig templateRuleConfig,
                                   RuleTemplateBindingContext context) {
    }
}
