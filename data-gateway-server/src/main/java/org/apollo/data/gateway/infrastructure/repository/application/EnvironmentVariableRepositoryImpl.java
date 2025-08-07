package org.apollo.data.gateway.infrastructure.repository.application;

import org.apollo.data.gateway.infrastructure.entity.application.EnvironmentVariable;
import org.apollo.data.gateway.infrastructure.mapper.EnvironmentVariableMapper;
import org.apollo.data.gateway.domain.repository.application.EnvironmentVariableRepository;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * API请求头定义 仓储实现类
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
}
