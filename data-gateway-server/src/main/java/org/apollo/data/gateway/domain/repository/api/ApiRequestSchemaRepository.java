package org.apollo.data.gateway.domain.repository.api;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestSchema;

/**
 * <p>
 * API请求体结构定义 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface ApiRequestSchemaRepository extends IService<ApiRequestSchema> {

    /**
     * 根据API ID 查询API请求体结构定义数据
     *
     * @param apiId API ID
     * @return ApiRequestSchema
     */
    ApiRequestSchema getByApiId(Long apiId);
}
