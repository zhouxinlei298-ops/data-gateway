package org.apollo.data.gateway.infrastructure.framework.mapping.mode;

import org.apollo.data.gateway.domain.model.dto.task.TaskFieldMappingDTO;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingModeEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 字段映射取值模式插件注册表。
 */
@Component
public class MappingModePluginRegistry {

    private final Map<MappingModeEnum, MappingModePlugin> plugins;

    public MappingModePluginRegistry() {
        this(List.of(
                new SourceValueMappingModePlugin(),
                new StaticValueMappingModePlugin(),
                new ValueMappingModePlugin(),
                new AdvancedMappingModePlugin()));
    }

    @Autowired
    public MappingModePluginRegistry(List<MappingModePlugin> plugins) {
        this.plugins = plugins.stream()
                .collect(Collectors.toUnmodifiableMap(MappingModePlugin::mode, Function.identity()));
    }

    public MappingModePlugin get(MappingModeEnum mode) {
        MappingModePlugin plugin = plugins.get(mode);
        if (plugin == null) {
            throw new IllegalArgumentException("未找到字段映射取值模式插件: " + mode);
        }
        return plugin;
    }

    public FieldMapping sanitize(TaskFieldMappingDTO source, FieldMapping target, MappingModeEnum mode) {
        return get(mode).sanitize(source, target);
    }
}
