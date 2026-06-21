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
 * <p>
 * 映射规则骨架插件。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
public interface MappingRuleSkeletonPlugin<T> {

    /**
     * 获取插件负责的规则类型。
     *
     * @return 规则类型
     */
    MappingRuleType ruleType();

    /**
     * 获取插件负责的规则配置模型类。
     *
     * <p>注册表会用该类的 {@code Fields} 内部类校验骨架字段和规则配置字段规格。</p>
     *
     * @return 规则配置模型类
     */
    Class<T> ruleClass();

    /**
     * 声明前端规则骨架。
     *
     * @return 规则骨架 VO
     */
    MappingRuleSkeletonVO skeleton();

    /**
     * 声明规则配置字段规格。
     *
     * @return 规则规格 key 到字段规格的映射
     */
    Map<String, RuleConfigSpec> ruleConfigSpecs();

    /**
     * 声明模板参数规格。
     *
     * @return 参数名到参数规格的映射
     */
    default Map<String, ParamSpec> paramSpecs() {
        return Collections.emptyMap();
    }

    /**
     * 根据规则配置推导默认模板参数名。
     *
     * @param ruleNode 规则配置 JSON 节点
     * @return 默认模板参数名列表
     */
    default List<String> defaultTemplateParamNames(JsonNode ruleNode) {
        return Collections.emptyList();
    }

    /**
     * 判断当前插件是否负责指定模板参数。
     *
     * @param name 模板参数名
     * @return 当前插件负责该参数时返回 true
     */
    default boolean supportsTemplateParam(String name) {
        return paramSpecs().containsKey(name);
    }

    /**
     * 判断模板参数是否已在绑定规则配置中完成解析。
     *
     * @param name       模板参数名
     * @param ruleConfig 绑定后的规则配置
     * @return 参数已解析时返回 true
     */
    default boolean isTemplateParamResolved(String name, MappingRuleConfig ruleConfig) {
        return true;
    }

    /**
     * 将规则 JSON 节点解析到统一规则配置对象的对应槽位。
     *
     * @param ruleNode     规则配置 JSON 节点
     * @param objectMapper JSON 解析器
     * @param ruleConfig   待写入的统一规则配置对象
     * @throws Exception 当 JSON 无法解析为对应规则模型时抛出
     */
    default void parseRuleConfig(JsonNode ruleNode, ObjectMapper objectMapper, MappingRuleConfig ruleConfig) throws Exception {
    }

    /**
     * 判断统一规则配置对象是否包含当前插件负责的规则配置。
     *
     * @param ruleConfig 统一规则配置对象
     * @return 包含当前规则配置时返回 true
     */
    default boolean hasRuleConfig(MappingRuleConfig ruleConfig) {
        return false;
    }

    /**
     * 合并当前插件负责的规则配置槽位。
     *
     * @param targetRuleConfig 目标规则配置对象
     * @param sourceRuleConfig 来源规则配置对象
     */
    default void mergeRuleConfig(MappingRuleConfig targetRuleConfig, MappingRuleConfig sourceRuleConfig) {
    }

    /**
     * 将模板规则配置合并到绑定规则配置中。
     *
     * @param bindingRuleConfig  绑定侧规则配置，会被合并结果更新
     * @param templateRuleConfig 模板侧规则配置
     * @param context            模板绑定上下文
     */
    default void mergeTemplateRule(MappingRuleConfig bindingRuleConfig,
                                   MappingRuleConfig templateRuleConfig,
                                   RuleTemplateBindingContext context) {
    }
}
