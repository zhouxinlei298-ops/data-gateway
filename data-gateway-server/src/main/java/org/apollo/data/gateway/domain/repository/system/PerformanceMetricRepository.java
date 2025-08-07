package org.apollo.data.gateway.domain.repository.system;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.system.PerformanceMetric;

/**
 * <p>
 * API性能指标表 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface PerformanceMetricRepository extends IService<PerformanceMetric> {

    void deleteByTenantId(String tenantId);
}
