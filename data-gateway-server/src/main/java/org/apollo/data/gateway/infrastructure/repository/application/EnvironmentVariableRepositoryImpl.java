package org.apollo.data.gateway.infrastructure.repository.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.apollo.data.gateway.infrastructure.entity.application.EnvironmentVariable;
import org.apollo.data.gateway.infrastructure.mapper.EnvironmentVariableMapper;
import org.apollo.data.gateway.domain.repository.application.EnvironmentVariableRepository;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.List;

/**
 * <p>
 * 应用环境变量 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-02
 */
@Repository
public class EnvironmentVariableRepositoryImpl extends ServiceImpl<EnvironmentVariableMapper, EnvironmentVariable> implements EnvironmentVariableRepository {

    @Override
    public void deleteByTenantId(String tenantId) {
        baseMapper.deleteByTenantId(tenantId);
    }

    @Override
    public List<EnvironmentVariable> listByAppId(String appId) {
        return baseMapper.selectList(new LambdaQueryWrapper<EnvironmentVariable>().eq(EnvironmentVariable::getAppId, appId));
    }
}
