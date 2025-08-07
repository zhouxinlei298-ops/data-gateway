package org.apollo.data.gateway.infrastructure.repository.api;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.api.ApiResponseFieldRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
import org.apollo.data.gateway.infrastructure.mapper.ApiResponseFieldMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * API响应字段定义 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class ApiResponseFieldRepositoryImpl extends ServiceImpl<ApiResponseFieldMapper, ApiResponseField> implements ApiResponseFieldRepository {

    @Override
    public void deleteByTenantId(String tenantId) {
        baseMapper.deleteByTenantId(tenantId);
    }
}
