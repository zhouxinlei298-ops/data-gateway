package org.apollo.data.gateway.domain.repository.application;

import org.apollo.data.gateway.infrastructure.entity.application.EnvironmentVariable;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * API请求头定义 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-02
 */
public interface EnvironmentVariableRepository extends IService<EnvironmentVariable> {

    void deleteByTenantId(String tenantId);
}
