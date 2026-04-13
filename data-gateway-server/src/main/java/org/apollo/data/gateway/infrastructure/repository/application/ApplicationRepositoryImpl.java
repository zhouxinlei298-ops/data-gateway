package org.apollo.data.gateway.infrastructure.repository.application;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.mapper.ApplicationMapper;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.apollo.gateway.common.entity.ApplicationData;
import com.github.sparkzxl.cache.service.CacheService;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/**
 * <p>
 * 应用信息 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class ApplicationRepositoryImpl extends ServiceImpl<ApplicationMapper, Application> implements ApplicationRepository {

    @Autowired
    private CacheService cacheService;

    @Override
    public ApplicationData getApplicationDataByAppId(String appId) {
        String applicationDataCacheId = StrUtil.format(CacheKeyDefinition.APPLICATION_DATA, appId);
        Function<String, ApplicationData> loader = k -> baseMapper.selectApplicationDataByAppId(appId);
        return cacheService.get(applicationDataCacheId, loader, Duration.ofDays(2));
    }

    @Override
    public Application getByAppId(String appId) {
        String applicationCacheId = StrUtil.format(CacheKeyDefinition.APPLICATION, RequestLocalContextHolder.getTenantId(), appId);
        Function<String, Application> loader = k -> baseMapper.selectByAppId(appId);
        return cacheService.get(applicationCacheId, loader, Duration.ofDays(2));
    }

    @Override
    public Application getDbByAppId(String appId) {
        return baseMapper.selectByAppId(appId);
    }

    @Override
    public Application getByAppType(String appType) {
        return baseMapper.selectOne(new LambdaQueryWrapper<Application>().eq(Application::getAppType, appType).last("limit 1"));
    }

    @Override
    public List<Application> listByAppTypeList(List<String> appTypeList) {
        return baseMapper.selectList(new LambdaQueryWrapper<Application>().in(Application::getAppType, appTypeList));
    }

    @Override
    public void clearApplicationDataCache(String appId) {
        String applicationDataCacheId = StrUtil.format(CacheKeyDefinition.APPLICATION_DATA, appId);
        if (cacheService.exists(applicationDataCacheId)) {
            cacheService.del(applicationDataCacheId);
        }
    }

    @Override
    public void clearApplicationCache(String tenantId, String appId) {
        String applicationCacheId = StrUtil.format(CacheKeyDefinition.APPLICATION, tenantId, appId);
        if (cacheService.exists(applicationCacheId)) {
            cacheService.del(applicationCacheId);
        }
        String applicationDataCacheId = StrUtil.format(CacheKeyDefinition.APPLICATION_DATA, appId);
        if (cacheService.exists(applicationDataCacheId)) {
            cacheService.del(applicationDataCacheId);
        }
    }

    @Override
    public void deleteByTenantId(String tenantId) {
        List<Application> applications = baseMapper.selectByTenantId(tenantId);
        if (CollectionUtils.isNotEmpty(applications)) {
            applications.forEach(application -> clearApplicationCache(tenantId, application.getAppId()));
        }
        baseMapper.deleteByTenantId(tenantId);
    }
}
