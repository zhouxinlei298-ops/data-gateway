package org.apollo.data.gateway.infrastructure.framework.mapping;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 * 字段映射插件执行轨迹。
 * 用于记录单个字段步骤中实际启用的运行期插件，避免日志逻辑感知具体插件分类。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
public class MappingPluginExecutionTrace {

    private final List<String> pluginNames = new ArrayList<>();

    private MappingPluginExecutionTrace() {
    }

    /**
     * 创建插件执行轨迹，并记录映射模式插件。
     *
     * @param mappingModePlugin 映射模式插件
     * @return 插件执行轨迹
     */
    public static MappingPluginExecutionTrace start(MappingRuntimePlugin mappingModePlugin) {
        MappingPluginExecutionTrace trace = new MappingPluginExecutionTrace();
        trace.record(mappingModePlugin);
        return trace;
    }

    /**
     * 记录实际启用的插件并原样返回该插件，便于执行链路内联使用。
     *
     * @param plugin 实际启用的插件
     * @param <T>    插件类型
     * @return 原插件实例
     */
    public <T extends MappingRuntimePlugin> T record(T plugin) {
        if (plugin != null) {
            pluginNames.add(plugin.pluginName());
        }
        return plugin;
    }

    /**
     * 获取实际启用插件的日志标识列表。
     *
     * @return 插件日志标识列表
     */
    public List<String> pluginNames() {
        return List.copyOf(pluginNames);
    }
}
