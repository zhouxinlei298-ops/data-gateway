package org.apollo.data.gateway.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 客户端配置上下文，保留旧版 {@link PlatformConfig.Config} 类型以兼容既有调用方。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @see RegisteredClient
 */
public final class PlatformSecurityContextHolder {

    private static final Map<String, PlatformConfig.Config> CONFIG_MAP = new ConcurrentHashMap<>();

    private static final Map<String, RegisteredTenant> TENANT_CONFIG_MAP = new ConcurrentHashMap<>();

    private PlatformSecurityContextHolder() {
    }

    /**
     * 批量注册旧契约配置。
     *
     * @param configList 配置列表，空列表忽略
     */
    public static void addAll(List<? extends PlatformConfig.Config> configList) {
        if (configList == null) {
            return;
        }
        for (PlatformConfig.Config config : configList) {
            add(config);
        }
    }

    /**
     * 注册旧契约配置。
     *
     * @param config 配置，空对象或 appId 为空忽略
     */
    public static void add(PlatformConfig.Config config) {
        if (config == null || config.getAppId() == null || config.getAppId().trim().isEmpty()) {
            return;
        }
        CONFIG_MAP.put(config.getAppId(), config);
    }

    /**
     * 兼容新版 Starter 的类型化注册入口。
     *
     * @param config 新版配置
     */
    public static void add(RegisteredClient config) {
        add((PlatformConfig.Config) config);
    }

    /**
     * 按 appId 获取旧契约配置。
     *
     * @param appId 应用标识
     * @return 原始配置
     */
    public static PlatformConfig.Config get(String appId) {
        PlatformConfig.Config config = CONFIG_MAP.get(appId);
        if (config == null) {
            throw new IllegalArgumentException("未找到appId为[" + appId + "]的配置");
        }
        return config;
    }

    /**
     * 获取启用 V3 的现代配置；旧配置只支持 V1/V2 与短信契约。
     *
     * @param appId 应用标识
     * @return 新版配置
     */
    public static RegisteredClient getRegisteredClient(String appId) {
        PlatformConfig.Config config = get(appId);
        if (!(config instanceof RegisteredClient)) {
            throw new IllegalArgumentException("V3 signature configuration is required");
        }
        return (RegisteredClient) config;
    }

    /**
     * 按应用获取新版配置；不存在时返回空值，供兼容性判断使用。
     *
     * @param appId 应用标识
     * @return 新版配置，未登记时为 {@code null}
     */
    public static RegisteredClient findRegisteredClient(String appId) {
        PlatformConfig.Config config = appId == null ? null : CONFIG_MAP.get(appId);
        return config instanceof RegisteredClient ? (RegisteredClient) config : null;
    }

    /**
     * 按租户获取配置，保持旧方法描述符和异常行为。
     *
     * @param tenantId 租户标识
     * @return 原始配置
     */
    public static PlatformConfig.Config getByTenantId(String tenantId) {
        for (PlatformConfig.Config config : CONFIG_MAP.values()) {
            if (tenantId != null && tenantId.equals(config.getTenantId())) {
                return config;
            }
        }
        throw new IllegalArgumentException("未找到tenantId[" + tenantId + "]对应appId的配置");
    }

    /**
     * 获取新版配置快照。
     *
     * @return 新版配置列表
     */
    public static List<RegisteredClient> configs() {
        List<RegisteredClient> clients = new ArrayList<>();
        for (PlatformConfig.Config config : CONFIG_MAP.values()) {
            if (config instanceof RegisteredClient) {
                clients.add((RegisteredClient) config);
            }
        }
        return clients;
    }

    /**
     * 清空配置，仅供同上下文初始化和测试使用。
     */
    public static void clear() {
        CONFIG_MAP.clear();
        TENANT_CONFIG_MAP.clear();
    }

    /**
     * 注册租户签名配置。
     *
     * @param config 租户配置，租户ID为空时忽略
     */
    public static void addTenant(RegisteredTenant config) {
        if (config == null || config.getTenantId() == null || config.getTenantId().trim().isEmpty()) {
            return;
        }
        TENANT_CONFIG_MAP.put(config.getTenantId(), config);
    }

    /**
     * 批量注册租户签名配置。
     *
     * @param configList 配置列表，空列表忽略
     */
    public static void addAllTenants(List<RegisteredTenant> configList) {
        if (configList == null) {
            return;
        }
        configList.forEach(PlatformSecurityContextHolder::addTenant);
    }

    /**
     * 按租户查找签名配置。
     *
     * @param tenantId 租户ID
     * @return 租户配置；未登记时返回 {@code null}
     */
    public static RegisteredTenant findRegisteredTenant(String tenantId) {
        return tenantId == null ? null : TENANT_CONFIG_MAP.get(tenantId);
    }

}
