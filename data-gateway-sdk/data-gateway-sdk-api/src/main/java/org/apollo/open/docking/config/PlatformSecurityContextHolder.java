package org.apollo.open.docking.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * <p>
 * 平台安全配置持有器
 * 以应用标识为键维护数据网关安全配置，供运行期按应用或租户读取。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-09-05 11:02:19
 */
public final class PlatformSecurityContextHolder {

    private static final Map<String, RegisteredClient> CONFIG_MAP = new ConcurrentHashMap<>();

    /**
     * 工具类不允许实例化。
     */
    private PlatformSecurityContextHolder() {
    }

    /**
     * 批量添加应用安全配置。
     *
     * @param configList 应用安全配置列表
     */
    public static void addAll(List<RegisteredClient> configList) {
        if (configList == null) {
            return;
        }
        for (RegisteredClient config : configList) {
            add(config);
        }
    }

    /**
     * 添加单个应用安全配置。
     *
     * <p>配置为空或应用标识为空时将被忽略。
     *
     * @param config 应用安全配置
     */
    public static void add(RegisteredClient config) {
        if (config == null || config.getAppId() == null || config.getAppId().trim().isEmpty()) {
            return;
        }
        CONFIG_MAP.put(config.getAppId(), config);
    }

    /**
     * 按应用标识获取安全配置。
     *
     * @param appId 应用标识
     * @return 应用安全配置
     * @throws IllegalStateException 配置不存在时抛出
     */
    public static RegisteredClient get(String appId) {
        RegisteredClient config = CONFIG_MAP.get(appId);
        if (config == null) {
            throw new IllegalStateException("未找到appId为[" + appId + "]的配置");
        }
        return config;
    }

    /**
     * 按租户标识获取安全配置。
     *
     * @param tenantId 租户标识
     * @return 应用安全配置
     * @throws IllegalStateException 配置不存在时抛出
     */
    public static RegisteredClient getByTenantId(String tenantId) {
        for (RegisteredClient config : CONFIG_MAP.values()) {
            if (tenantId != null && tenantId.equals(config.getTenantId())) {
                return config;
            }
        }
        throw new IllegalStateException("未找到tenantId[" + tenantId + "]对应appId的配置");
    }

    /**
     * 获取全部应用安全配置。
     *
     * @return 应用安全配置列表
     */
    public static List<RegisteredClient> configs() {
        return new ArrayList<>(CONFIG_MAP.values());
    }

    /**
     * 清空全部应用安全配置。
     */
    public static void clear() {
        CONFIG_MAP.clear();
    }
}
