package org.apollo.open.docking.config;

import com.google.common.collect.Maps;
import io.seata.common.util.CollectionUtils;
import org.springframework.util.Assert;
import org.springframework.util.ObjectUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * description:
 *
 * @author zhouxinlei
 * @since 2023-12-12 14:42:41
 */
public class PlatformSecurityContextHolder {

    private static final Map<String, PlatformConfig.Config> CONFIG_MAP = Maps.newHashMap();

    public static void addAll(List<PlatformConfig.Config> configList) {
        if (CollectionUtils.isNotEmpty(configList)) {
            for (PlatformConfig.Config config : configList) {
                CONFIG_MAP.put(config.getAppId(), config);
            }
        }
    }

    public static void add(PlatformConfig.Config config) {
        if (ObjectUtils.isEmpty(config)) {
            return;
        }
        CONFIG_MAP.put(config.getAppId(), config);
    }

    public static PlatformConfig.Config get(String appId) {
        PlatformConfig.Config config = CONFIG_MAP.get(appId);
        Assert.notNull(config, "未找到appId为[" + appId + "]的配置");
        return config;
    }

    public static PlatformConfig.Config getByTenantId(String tenantId) {
        List<PlatformConfig.Config> configs = new ArrayList<>(CONFIG_MAP.values());
        Optional<PlatformConfig.Config> configOptional = configs.stream().filter(x -> x.getTenantId().equals(tenantId)).findFirst();
        Assert.isTrue(configOptional.isPresent(), "未找到tenantId[" + tenantId + "]对应appId的配置");
        return configOptional.get();
    }
}
