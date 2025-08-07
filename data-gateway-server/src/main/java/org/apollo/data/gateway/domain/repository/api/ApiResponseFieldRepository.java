package org.apollo.data.gateway.domain.repository.api;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;

/**
 * <p>
 * API响应字段定义 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface ApiResponseFieldRepository extends IService<ApiResponseField> {

    void deleteByTenantId(String tenantId);

}
