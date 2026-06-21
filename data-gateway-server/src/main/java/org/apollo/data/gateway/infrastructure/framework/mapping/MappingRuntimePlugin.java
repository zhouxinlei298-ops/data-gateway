package org.apollo.data.gateway.infrastructure.framework.mapping;

/**
 * <p>
 * 映射运行期插件统一标识接口。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
public interface MappingRuntimePlugin {

    /**
     * 获取插件日志标识。
     *
     * @return 插件日志标识，默认使用实现类简单类名
     */
    default String pluginName() {
        return getClass().getSimpleName();
    }
}
