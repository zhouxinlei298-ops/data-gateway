package org.apollo.data.gateway.infrastructure.repository.cache;

import com.github.sparkzxl.core.entity.cache.CacheKeyBuilder;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.jetbrains.annotations.NotNull;

/**
 * description: 字典项类型缓存key
 *
 * @author zhouxinlei
 * @since 2024-04-18 11:25:23
 */
public class DictDataTypeCacheKeyBuilder implements CacheKeyBuilder {

    @NotNull
    @Override
    public String getTenant() {
        return "";
    }

    @NotNull
    @Override
    public String getPrefix() {
        return CacheKeyDefinition.DICT_DATA_TYPE;
    }

}
