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
 * <p>
 * 映射规则骨架定义聚合入口。
 *
 * <p>规则模板“骨架”由 {@link org.apollo.data.gateway.infrastructure.framework.mapping.skeleton.MappingRuleSkeletonPlugin}
 * 按规则类型声明，本类负责聚合骨架、参数规格和模板参数解析状态。
 * 字段名本身不使用枚举约束，因为字段名属于具体骨架配置，新增字段时应保持配置式扩展；
 * 需要枚举化的是跨前后端协议能力，例如规则类型、子类型、前端组件、模板参数类型、默认策略和固定下拉选项值。</p>
 *
 * <p>字段 placeholder 使用 {@code ${paramName}} 时，{@code paramName} 会被 {@link MappingRuleTemplateParamResolver}
 * 识别为模板参数，并从 {@link #paramSpecs()} 中读取标签、类型、默认策略与选项。</p>
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Component
public class MappingRuleSkeletonProvider {

    private final MappingRuleSkeletonPluginRegistry mappingRuleSkeletonPluginRegistry;

    public MappingRuleSkeletonProvider() {
        this(new MappingRuleSkeletonPluginRegistry());
    }

    /**
     * 创建规则骨架聚合入口。
     *
     * @param mappingRuleSkeletonPluginRegistry 规则骨架插件注册表
     */
    @Autowired
    public MappingRuleSkeletonProvider(MappingRuleSkeletonPluginRegistry mappingRuleSkeletonPluginRegistry) {
        this.mappingRuleSkeletonPluginRegistry = mappingRuleSkeletonPluginRegistry;
    }

    /**
     * 获取所有规则类型的前端骨架定义。
     *
     * @return 按规则类型顺序排列的骨架列表
     */
    public List<MappingRuleSkeletonVO> list() {
        return mappingRuleSkeletonPluginRegistry.listSkeletons();
    }

    /**
     * 按模板参数名查找参数规格。
     *
     * @param name 模板参数名
     * @return 参数规格；不存在时为空
     */
    public Optional<ParamSpec> findParamSpec(String name) {
        return Optional.ofNullable(paramSpecs().get(name));
    }

    /**
     * 获取所有规则模板参数规格。
     *
     * @return 参数名到参数规格的映射
     */
    public Map<String, ParamSpec> paramSpecs() {
        return mappingRuleSkeletonPluginRegistry.paramSpecs();
    }

    /**
     * 按规则类型和子类型查找规则配置字段规格。
     *
     * @param ruleType 规则类型名称
     * @param subtype  规则子类型
     * @return 规则配置字段规格；不存在时为空
     */
    public Optional<RuleConfigSpec> findRuleConfigSpec(String ruleType, String subtype) {
        return Optional.ofNullable(ruleConfigSpecs().get(RuleConfigSpec.key(ruleType, subtype)));
    }

    /**
     * 按规则类型和子类型查找规则配置字段规格。
     *
     * @param ruleType 规则类型
     * @param subtype  规则子类型
     * @return 规则配置字段规格；不存在时为空
     */
    public Optional<RuleConfigSpec> findRuleConfigSpec(MappingRuleType ruleType, String subtype) {
        return findRuleConfigSpec(ruleType.name(), subtype);
    }

    /**
     * 判断模板参数是否已在绑定规则配置中完成解析。
     *
     * @param name       模板参数名
     * @param ruleConfig 绑定后的规则配置
     * @return 已解析返回 true；未知参数默认视为已解析
     */
    public boolean isTemplateParamResolved(String name, MappingRuleConfig ruleConfig) {
        return mappingRuleSkeletonPluginRegistry.isTemplateParamResolved(name, ruleConfig);
    }

    /**
     * 根据规则节点推导默认模板参数名。
     *
     * @param ruleType 规则类型
     * @param ruleNode 规则配置 JSON 节点
     * @return 默认模板参数名列表
     */
    public List<String> defaultTemplateParamNames(MappingRuleType ruleType, JsonNode ruleNode) {
        return mappingRuleSkeletonPluginRegistry.defaultTemplateParamNames(ruleType, ruleNode);
    }

    /**
     * 获取规则骨架中用于区分子类型的字段名。
     *
     * @param ruleType 规则类型
     * @return typeField 字段名；规则无子类型字段时为空
     */
    public Optional<String> typeField(MappingRuleType ruleType) {
        return mappingRuleSkeletonPluginRegistry.typeField(ruleType);
    }

    /**
     * 将模板规则配置合并到绑定规则配置中。
     *
     * @param ruleType           规则类型
     * @param bindingRuleConfig  绑定侧规则配置，会被合并结果更新
     * @param templateRuleConfig 模板侧规则配置
     * @param context            模板绑定上下文
     */
    public void mergeTemplateRule(MappingRuleType ruleType,
                                  MappingRuleConfig bindingRuleConfig,
                                  MappingRuleConfig templateRuleConfig,
                                  RuleTemplateBindingContext context) {
        mappingRuleSkeletonPluginRegistry.mergeTemplateRule(ruleType, bindingRuleConfig, templateRuleConfig, context);
    }

    /**
     * 将规则 JSON 节点解析到统一规则配置对象的对应槽位。
     *
     * @param ruleType     规则类型
     * @param ruleNode     规则配置 JSON 节点
     * @param objectMapper JSON 解析器
     * @param ruleConfig   待写入的规则配置对象
     * @throws Exception 当规则配置无法解析为对应规则模型时抛出
     */
    public void parseRuleConfig(MappingRuleType ruleType,
                                JsonNode ruleNode,
                                ObjectMapper objectMapper,
                                MappingRuleConfig ruleConfig) throws Exception {
        mappingRuleSkeletonPluginRegistry.parseRuleConfig(ruleType, ruleNode, objectMapper, ruleConfig);
    }

    /**
     * 判断统一规则配置对象中是否包含指定规则类型的配置。
     *
     * @param ruleType   规则类型
     * @param ruleConfig 规则配置对象
     * @return 包含对应规则配置时返回 true
     */
    public boolean hasRuleConfig(MappingRuleType ruleType, MappingRuleConfig ruleConfig) {
        return mappingRuleSkeletonPluginRegistry.hasRuleConfig(ruleType, ruleConfig);
    }

    /**
     * 合并指定规则类型的配置槽位。
     *
     * @param ruleType         规则类型
     * @param targetRuleConfig 目标规则配置对象
     * @param sourceRuleConfig 来源规则配置对象
     */
    public void mergeRuleConfig(MappingRuleType ruleType,
                                MappingRuleConfig targetRuleConfig,
                                MappingRuleConfig sourceRuleConfig) {
        mappingRuleSkeletonPluginRegistry.mergeRuleConfig(ruleType, targetRuleConfig, sourceRuleConfig);
    }

    /**
     * 获取已注册规则类型列表。
     *
     * @return 按规则类型顺序排列的规则类型列表
     */
    public List<MappingRuleType> ruleTypes() {
        return mappingRuleSkeletonPluginRegistry.ruleTypes();
    }

    /**
     * 从模板参数 JSON 中提取 required=true 的参数名。
     *
     * @param templateParams 模板参数 JSON 数组字符串
     * @return 必填模板参数名列表；空字符串或非数组返回空列表
     * @throws IllegalArgumentException 当模板参数 JSON 非法时抛出
     */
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

    /**
     * 获取所有规则配置字段规格。
     *
     * @return 规则规格 key 到字段规格的映射
     */
    public Map<String, RuleConfigSpec> ruleConfigSpecs() {
        return mappingRuleSkeletonPluginRegistry.ruleConfigSpecs();
    }
}
