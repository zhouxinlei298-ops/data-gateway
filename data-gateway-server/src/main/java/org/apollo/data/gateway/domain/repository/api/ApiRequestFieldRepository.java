package org.apollo.data.gateway.domain.repository.api;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;

/**
 * <p>
 * API请求字段定义 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface ApiRequestFieldRepository extends IService<ApiRequestField> {


    void deleteByTenantId(String tenantId);
}
