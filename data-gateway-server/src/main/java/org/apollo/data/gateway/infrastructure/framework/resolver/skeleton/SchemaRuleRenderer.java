package org.apollo.data.gateway.infrastructure.framework.resolver.skeleton;

import cn.hutool.crypto.digest.DigestUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.github.sparkzxl.core.support.ArgumentException;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleKindEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleSkeletonTypeEnum;
import org.springframework.stereotype.Component;

/**
 * 模板保存和预览共用的渲染入口。输出紧凑 JSON，保留候选字段优先级。
 *
 * @author zhouxinlei
 * @since 2026-12-30
 * @see SchemaRuleSkeletonPluginRegistry
 */
@Component
public class SchemaRuleRenderer {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final SchemaRuleSkeletonPluginRegistry registry;
    private final SchemaRuleValidator validator;

    /**
     * @param registry 按规则种类注册的骨架
     * @param validator 与导入路径共用的结构校验器
     */
    public SchemaRuleRenderer(SchemaRuleSkeletonPluginRegistry registry, SchemaRuleValidator validator) {
        this.registry = registry;
        this.validator = validator;
    }

    /**
     * @param kind 结构规则种类
     * @param type 此种类下的模板类型
     * @param skeletonConfig 管理端按槽位提交的 JSON 对象
     * @return 可物化的定义、定义摘要值和业务说明
     */
    public RenderedRule render(SchemaRuleKindEnum kind, SchemaRuleSkeletonTypeEnum type, String skeletonConfig) {
        var plugin = registry.resolve(kind, type);
        try {
            if (skeletonConfig == null || !(MAPPER.readTree(skeletonConfig) instanceof ObjectNode config)) {
                throw new ArgumentException("模板配置必须是 JSON 对象");
            }
            var rule = plugin.render(type, config);
            String definition = MAPPER.writeValueAsString(rule.definition());
            validator.validate(kind, definition);
            return new RenderedRule(definition, DigestUtil.sha256Hex(definition), rule.summary());
        } catch (JsonProcessingException ex) {
            throw new ArgumentException("模板配置格式错误，请检查配置项");
        }
    }

    public record RenderedRule(String definition, String definitionHash, String summary) {
    }
}
