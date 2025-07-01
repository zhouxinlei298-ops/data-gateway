package org.apollo.data.gateway.infrastructure.repository.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationData;
import org.apollo.data.gateway.infrastructure.mapper.ApplicationMapper;
import org.springframework.stereotype.Repository;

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

    @Override
    public ApplicationData getApplicationDataByAppId(String appId) {
        return baseMapper.selectApplicationDataByAppId(appId);
    }

    @Override
    public Application getByAppId(String appId) {
        return baseMapper.selectByAppId(appId);
    }

    @Override
    public Application getByAppType(String appType) {
        return baseMapper.selectOne(new LambdaQueryWrapper<Application>().eq(Application::getAppType, appType).last("limit 1"));
    }
}
