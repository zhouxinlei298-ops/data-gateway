package org.apollo.data.gateway.infrastructure.framework.mapping.skeleton;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleSkeletonVO;
import org.apollo.data.gateway.infrastructure.framework.mapping.ComposeRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.ComposeRuleType;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleConfig;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleSkeletonComponent;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleSkeletonFieldNames;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleTemplateParamType;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleType;
import org.apollo.data.gateway.infrastructure.framework.mapping.ParamSpec;
import org.apollo.data.gateway.infrastructure.framework.mapping.RuleConfigSpec;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class ComposeRuleSkeletonPlugin extends AbstractMappingRuleSkeletonPlugin {

    @Override
    public MappingRuleType ruleType() {
        return MappingRuleType.COMPOSE;
    }

    @Override
    public MappingRuleSkeletonVO skeleton() {
        return new MappingRuleSkeletonVO()
                .setRuleType(ruleType().name())
                .setTypeField(MappingRuleSkeletonFieldNames.FIELD_TYPE)
                .setTypeLabel("合成方式")
                .setSubtypes(List.of(
                        subtype(ComposeRuleType.TEMPLATE.name(), "模板合成", "ComposeRule.type=TEMPLATE，通过 sourceFieldPaths 读取源值后渲染 template。",
                                List.of(
                                        field(MappingRuleSkeletonFieldNames.PARAM_SOURCE_FIELD_PATHS, "合成源字段路径", MappingRuleSkeletonComponent.TAGS,
                                                "模板参数中会渲染为源字段多选；JSON 中保持数组结构。", null),
                                        field(MappingRuleSkeletonFieldNames.PARAM_SEPARATOR, "分隔符", MappingRuleSkeletonComponent.INPUT, null, null),
                                        field(MappingRuleSkeletonFieldNames.PARAM_TEMPLATE, "合成模板", MappingRuleSkeletonComponent.TEXTAREA,
                                                "运行期合成模板支持按源字段末级名称替换，例如 ${firstName}-${lastName}。", null)
                                ))
                ));
    }

    @Override
    public Map<String, RuleConfigSpec> ruleConfigSpecs() {
        Map<String, RuleConfigSpec> specs = new LinkedHashMap<>();
        putRuleSpec(specs, ruleType().name(), ComposeRuleType.TEMPLATE.name(),
                List.of(MappingRuleSkeletonFieldNames.FIELD_TYPE,
                        MappingRuleSkeletonFieldNames.PARAM_SOURCE_FIELD_PATHS,
                        MappingRuleSkeletonFieldNames.PARAM_SEPARATOR,
                        MappingRuleSkeletonFieldNames.PARAM_TEMPLATE),
                List.of(MappingRuleSkeletonFieldNames.FIELD_TYPE,
                        MappingRuleSkeletonFieldNames.PARAM_SOURCE_FIELD_PATHS));
        return specs;
    }

    @Override
    public Map<String, ParamSpec> paramSpecs() {
        Map<String, ParamSpec> specs = new LinkedHashMap<>();
        putParamSpec(specs, MappingRuleSkeletonFieldNames.PARAM_SOURCE_FIELD_PATHS, "合成源字段", MappingRuleTemplateParamType.SOURCE_FIELD_PATHS,
                "请选择合成源字段", null, null);
        putParamSpec(specs, MappingRuleSkeletonFieldNames.PARAM_SEPARATOR, "分隔符", MappingRuleTemplateParamType.TEXT,
                "例如 .、-、/、空格", null, null);
        putParamSpec(specs, MappingRuleSkeletonFieldNames.PARAM_TEMPLATE, "合成模板", MappingRuleTemplateParamType.TEXT,
                "例如 ${firstName}-${lastName}", null, null);
        return specs;
    }

    @Override
    public boolean isTemplateParamResolved(String name, MappingRuleConfig ruleConfig) {
        return switch (name) {
            case MappingRuleSkeletonFieldNames.PARAM_SOURCE_FIELD_PATHS -> ruleConfig.getComposeRule() != null
                    && CollectionUtils.isNotEmpty(ruleConfig.getComposeRule().getSourceFieldPaths())
                    && ruleConfig.getComposeRule().getSourceFieldPaths().stream()
                    .allMatch(value -> hasText(value) && !placeholder(MappingRuleSkeletonFieldNames.PARAM_SOURCE_FIELD_PATHS).equals(value));
            case MappingRuleSkeletonFieldNames.PARAM_SEPARATOR -> ruleConfig.getComposeRule() != null
                    && ruleConfig.getComposeRule().getSeparator() != null;
            case MappingRuleSkeletonFieldNames.PARAM_TEMPLATE -> ruleConfig.getComposeRule() != null
                    && hasText(ruleConfig.getComposeRule().getTemplate());
            default -> true;
        };
    }

    @Override
    public void parseRuleConfig(JsonNode ruleNode, ObjectMapper objectMapper, MappingRuleConfig ruleConfig) throws Exception {
        ruleConfig.setComposeRule(objectMapper.treeToValue(ruleNode, ComposeRule.class));
    }

    @Override
    public boolean hasRuleConfig(MappingRuleConfig ruleConfig) {
        return ruleConfig != null && ruleConfig.getComposeRule() != null;
    }

    @Override
    public void mergeRuleConfig(MappingRuleConfig targetRuleConfig, MappingRuleConfig sourceRuleConfig) {
        if (targetRuleConfig != null && sourceRuleConfig != null) {
            targetRuleConfig.setComposeRule(sourceRuleConfig.getComposeRule());
        }
    }

    @Override
    public void mergeTemplateRule(MappingRuleConfig bindingRuleConfig,
                                  MappingRuleConfig templateRuleConfig,
                                  RuleTemplateBindingContext context) {
        ComposeRule templateRule = templateRuleConfig.getComposeRule();
        if (templateRule == null) {
            return;
        }
        ComposeRule bindingRule = bindingRuleConfig.getComposeRule();
        List<String> sourceFieldPaths = resolveSourceFieldPathsTemplate(
                templateRule.getSourceFieldPaths(),
                bindingRule == null ? null : bindingRule.getSourceFieldPaths(),
                context == null ? null : context.singletonSourceFieldPath());
        String separator = resolveStringTemplate(
                templateRule.getSeparator(),
                bindingRule == null ? null : bindingRule.getSeparator(),
                placeholder(MappingRuleSkeletonFieldNames.PARAM_SEPARATOR));
        String template = resolveComposeTemplate(
                templateRule.getTemplate(),
                bindingRule == null ? null : bindingRule.getTemplate(),
                sourceFieldPaths,
                separator);
        bindingRuleConfig.setComposeRule(ComposeRule.builder()
                .type(templateRule.getType())
                .sourceFieldPaths(sourceFieldPaths)
                .separator(separator)
                .template(template)
                .build());
    }
}
