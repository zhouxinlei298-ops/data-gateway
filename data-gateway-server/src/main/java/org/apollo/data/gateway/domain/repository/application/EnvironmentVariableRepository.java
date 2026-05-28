package org.apollo.data.gateway.domain.repository.application;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.application.EnvironmentVariable;

import java.util.List;

/**
 * <p>
 * 应用环境变量 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-02
 */
public interface EnvironmentVariableRepository extends IService<EnvironmentVariable> {

    void deleteByTenantId(String tenantId);

    /**
     * 根据appId查询应用环境变量列表
     *
     * @param appId 应用ID
     * @return List<EnvironmentVariable>
     */
    List<EnvironmentVariable> listByAppId(String appId);

    void clearEnvironmentVariableCache(String appId);
}
