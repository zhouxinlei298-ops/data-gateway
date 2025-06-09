package org.apollo.data.gateway.infrastructure.repository.api;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.api.ApiResponseSchemaRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseSchema;
import org.apollo.data.gateway.infrastructure.mapper.ApiResponseSchemaMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * API响应体结构定义 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class ApiResponseSchemaRepositoryImpl extends ServiceImpl<ApiResponseSchemaMapper, ApiResponseSchema> implements ApiResponseSchemaRepository {

}
