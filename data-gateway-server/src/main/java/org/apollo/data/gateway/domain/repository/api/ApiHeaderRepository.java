package org.apollo.data.gateway.domain.repository.api;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.api.ApiHeader;

/**
 * <p>
 * API请求头定义 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface ApiHeaderRepository extends IService<ApiHeader> {


    void deleteByTenantId(String tenantId);
}
