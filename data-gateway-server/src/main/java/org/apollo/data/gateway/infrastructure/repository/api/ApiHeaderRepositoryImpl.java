package org.apollo.data.gateway.infrastructure.repository.api;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.api.ApiHeaderRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiHeader;
import org.apollo.data.gateway.infrastructure.mapper.ApiHeaderMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * API请求头定义 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class ApiHeaderRepositoryImpl extends ServiceImpl<ApiHeaderMapper, ApiHeader> implements ApiHeaderRepository {

    @Override
    public void deleteByTenantId(String tenantId) {
        baseMapper.deleteByTenantId(tenantId);
    }
}
