package org.apollo.data.gateway.infrastructure.repository.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.api.ApiRequestSchemaRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestSchema;
import org.apollo.data.gateway.infrastructure.mapper.ApiRequestSchemaMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * API请求体结构定义 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class ApiRequestSchemaRepositoryImpl extends ServiceImpl<ApiRequestSchemaMapper, ApiRequestSchema> implements ApiRequestSchemaRepository {

    @Override
    public ApiRequestSchema getByApiId(Long apiId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<ApiRequestSchema>()
                .eq(ApiRequestSchema::getSchemaDefinition, apiId).last("limit 1"));
    }
}
