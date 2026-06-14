package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleSkeletonVO;
import org.apollo.data.gateway.infrastructure.framework.mapping.skeleton.MappingRuleSkeletonPluginRegistry;
import org.apollo.data.gateway.infrastructure.framework.mapping.skeleton.RuleTemplateBindingContext;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 映射规则骨架定义聚合入口。
 *
 * <p>规则模板“骨架”由 {@link org.apollo.data.gateway.infrastructure.framework.mapping.skeleton.MappingRuleSkeletonPlugin}
 * 按规则类型声明，本类负责聚合骨架、参数规格和模板参数解析状态。
 * 字段名本身不使用枚举约束，因为字段名属于具体骨架配置，新增字段时应保持配置式扩展；
 * 需要枚举化的是跨前后端协议能力，例如规则类型、子类型、前端组件、模板参数类型、默认策略和固定下拉选项值。</p>
 *
 * <p>字段 placeholder 使用 {@code ${paramName}} 时，{@code paramName} 会被 {@link MappingRuleTemplateParamResolver}
 * 识别为模板参数，并从 {@link #paramSpecs()} 中读取标签、类型、默认策略与选项。</p>
 */
@Component
public class MappingRuleSkeletonProvider {

    private final MappingRuleSkeletonPluginRegistry mappingRuleSkeletonPluginRegistry;

    public MappingRuleSkeletonProvider() {
        this(new MappingRuleSkeletonPluginRegistry());
    }

    @Autowired
    public MappingRuleSkeletonProvider(MappingRuleSkeletonPluginRegistry mappingRuleSkeletonPluginRegistry) {
        this.mappingRuleSkeletonPluginRegistry = mappingRuleSkeletonPluginRegistry;
    }

    public List<MappingRuleSkeletonVO> list() {
        return mappingRuleSkeletonPluginRegistry.listSkeletons();
    }

    public Optional<ParamSpec> findParamSpec(String name) {
        return Optional.ofNullable(paramSpecs().get(name));
    }

    public Map<String, ParamSpec> paramSpecs() {
        return mappingRuleSkeletonPluginRegistry.paramSpecs();
    }

    public Optional<RuleConfigSpec> findRuleConfigSpec(String ruleType, String subtype) {
        return Optional.ofNullable(ruleConfigSpecs().get(RuleConfigSpec.key(ruleType, subtype)));
    }

    public Optional<RuleConfigSpec> findRuleConfigSpec(MappingRuleType ruleType, String subtype) {
        return findRuleConfigSpec(ruleType.name(), subtype);
    }

    public boolean isTemplateParamResolved(String name, MappingRuleConfig ruleConfig) {
        return mappingRuleSkeletonPluginRegistry.isTemplateParamResolved(name, ruleConfig);
    }

    public List<String> defaultTemplateParamNames(MappingRuleType ruleType, JsonNode ruleNode) {
        return mappingRuleSkeletonPluginRegistry.defaultTemplateParamNames(ruleType, ruleNode);
    }

    public Optional<String> typeField(MappingRuleType ruleType) {
        return mappingRuleSkeletonPluginRegistry.typeField(ruleType);
    }

    public void mergeTemplateRule(MappingRuleType ruleType,
                                  MappingRuleConfig bindingRuleConfig,
                                  MappingRuleConfig templateRuleConfig,
                                  RuleTemplateBindingContext context) {
        mappingRuleSkeletonPluginRegistry.mergeTemplateRule(ruleType, bindingRuleConfig, templateRuleConfig, context);
    }

    public void parseRuleConfig(MappingRuleType ruleType,
                                JsonNode ruleNode,
                                ObjectMapper objectMapper,
                                MappingRuleConfig ruleConfig) throws Exception {
        mappingRuleSkeletonPluginRegistry.parseRuleConfig(ruleType, ruleNode, objectMapper, ruleConfig);
    }

    public boolean hasRuleConfig(MappingRuleType ruleType, MappingRuleConfig ruleConfig) {
        return mappingRuleSkeletonPluginRegistry.hasRuleConfig(ruleType, ruleConfig);
    }

    public void mergeRuleConfig(MappingRuleType ruleType,
                                MappingRuleConfig targetRuleConfig,
                                MappingRuleConfig sourceRuleConfig) {
        mappingRuleSkeletonPluginRegistry.mergeRuleConfig(ruleType, targetRuleConfig, sourceRuleConfig);
    }

    public List<MappingRuleType> ruleTypes() {
        return mappingRuleSkeletonPluginRegistry.ruleTypes();
    }

    public List<String> requiredTemplateParamNames(String templateParams) {
        if (templateParams == null || templateParams.isBlank()) {
            return List.of();
        }
        JsonNode paramsNode;
        try {
            paramsNode = DataMappingRequestResolver.OBJECT_MAPPER.readTree(templateParams);
        } catch (Exception ex) {
            throw new IllegalArgumentException("模板参数配置不是合法JSON", ex);
        }
        if (!paramsNode.isArray()) {
            return List.of();
        }
        List<String> names = new ArrayList<>();
        for (JsonNode paramNode : paramsNode) {
            if (!paramNode.path("required").asBoolean(false)) {
                continue;
            }
            String name = paramNode.path("name").asText(null);
            if (name != null) {
                names.add(name);
            }
        }
        return names;
    }

    public Map<String, RuleConfigSpec> ruleConfigSpecs() {
        return mappingRuleSkeletonPluginRegistry.ruleConfigSpecs();
    }
}
