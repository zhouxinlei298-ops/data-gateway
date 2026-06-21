package org.apollo.data.gateway.infrastructure.repository.cache;

import com.github.sparkzxl.core.entity.cache.CacheKeyBuilder;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;

/**
 * description: 字典项缓存key
 *
 * @author zhouxinlei
 * @since 2024-04-18 11:25:23
 */
public class DictCacheKeyBuilder implements CacheKeyBuilder {

    @NotNull
    @Override
    public String getTenant() {
        return "";
    }

    @NotNull
    @Override
    public String getPrefix() {
        return CacheKeyDefinition.DICT;
    }

    @Override
    public Duration getExpire() {
        return Duration.ofHours(24);
    }
}
