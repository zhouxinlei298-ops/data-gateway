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
 * <p>
 * 字段映射取值模式插件注册表。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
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

    /**
     * 创建映射模式插件注册表。
     *
     * @param plugins 映射模式插件列表，按 {@link MappingModePlugin#mode()} 建立索引
     */
    @Autowired
    public MappingModePluginRegistry(List<MappingModePlugin> plugins) {
        this.plugins = plugins.stream()
                .collect(Collectors.toUnmodifiableMap(MappingModePlugin::mode, Function.identity()));
    }

    /**
     * 获取指定模式的插件。
     *
     * @param mode 映射模式
     * @return 对应模式插件
     * @throws IllegalArgumentException 当模式没有注册插件时抛出
     */
    public MappingModePlugin get(MappingModeEnum mode) {
        MappingModePlugin plugin = plugins.get(mode);
        if (plugin == null) {
            throw new IllegalArgumentException("未找到字段映射取值模式插件: " + mode);
        }
        return plugin;
    }

    /**
     * 委托对应模式插件清理字段映射保存参数。
     *
     * @param source 保存请求 DTO
     * @param target 待保存字段映射实体
     * @param mode   映射模式
     * @return 清理后的字段映射实体
     */
    public FieldMapping sanitize(TaskFieldMappingDTO source, FieldMapping target, MappingModeEnum mode) {
        return get(mode).sanitize(source, target);
    }
}
