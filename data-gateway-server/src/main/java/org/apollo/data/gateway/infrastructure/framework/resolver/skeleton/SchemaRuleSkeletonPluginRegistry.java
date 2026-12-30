package org.apollo.data.gateway.infrastructure.framework.resolver.skeleton;

import com.github.sparkzxl.core.support.ArgumentException;
import org.apollo.data.gateway.infrastructure.framework.enums.RequestSchemaDatasourceEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.RequestSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.ResponseDataSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.ResponseSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleKindEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleSkeletonTypeEnum;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 按种类注册骨架，保证界面声明与运行时能处理的角色一致。
 *
 * @author zhouxinlei
 * @since 2026-12-30
 * @see SchemaRuleSkeletonPlugin
 */
@Component
public class SchemaRuleSkeletonPluginRegistry {

    private final Map<SchemaRuleKindEnum, SchemaRuleSkeletonPlugin> plugins = new EnumMap<>(SchemaRuleKindEnum.class);
    private final List<SchemaRuleSkeletonVO> skeletons;

    /**
     * @param candidates Spring 注入的全部插件，每个种类恰有一个
     */
    public SchemaRuleSkeletonPluginRegistry(List<SchemaRuleSkeletonPlugin> candidates) {
        for (var plugin : candidates) {
            if (!plugin.roles().stream().allMatch(role -> isSupported(plugin.kind(), role))) {
                throw new IllegalArgumentException("结构规则使用了运行时不支持的角色或来源：" + plugin.kind());
            }
            if (plugins.putIfAbsent(plugin.kind(), plugin) != null) {
                throw new IllegalArgumentException("结构规则骨架重复注册：" + plugin.kind());
            }
        }
        if (plugins.size() != SchemaRuleKindEnum.values().length) {
            throw new IllegalArgumentException("结构规则骨架注册不完整");
        }
        skeletons = plugins.values().stream().flatMap(plugin -> plugin.skeletons().stream()).toList();
    }

    private boolean isSupported(SchemaRuleKindEnum kind, String role) {
        return switch (kind) {
            case REQUEST_DATA -> Arrays.stream(RequestSchemaRoleEnum.values()).anyMatch(r -> r.getCode().equals(role));
            case RESPONSE_RESULT -> ResponseSchemaRoleEnum.get(role) != null;
            case RESPONSE_DATA -> ResponseDataSchemaRoleEnum.RESPONSE_DATA.getCode().equals(role);
            case TARGET_PARAM_RULE -> RequestSchemaDatasourceEnum.get(role) != null;
        };
    }

    /** @return 依种类和插件声明顺序排列的模板类型与界面规格 */
    public List<SchemaRuleSkeletonVO> list() {
        return skeletons;
    }

    SchemaRuleSkeletonPlugin resolve(SchemaRuleKindEnum kind, SchemaRuleSkeletonTypeEnum type) {
        if (skeletons.stream().noneMatch(item -> item.schemaKind() == kind && item.skeletonType() == type)) {
            throw new ArgumentException("请选择与结构规则匹配的模板类型");
        }
        return plugins.get(kind);
    }
}
