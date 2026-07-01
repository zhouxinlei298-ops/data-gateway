package org.apollo.data.gateway.application.service.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.entity.cache.CacheExpireKey;

/**
 * description: 应用缓存 服务类
 *
 * @author zhouxinlei
 * @since 2025-01-07 11:27:37
 */
public interface ApplicationCacheService {

    Page<CacheExpireKey> findKeyPage(Integer current, Integer size, String key);

    boolean delKey(String key);

    boolean clearByKey(String key);

}
