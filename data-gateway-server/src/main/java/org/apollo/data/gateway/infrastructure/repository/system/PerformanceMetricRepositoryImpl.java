package org.apollo.data.gateway.infrastructure.repository.system;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.system.PerformanceMetricRepository;
import org.apollo.data.gateway.infrastructure.entity.system.PerformanceMetric;
import org.apollo.data.gateway.infrastructure.mapper.PerformanceMetricMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * API性能指标表 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class PerformanceMetricRepositoryImpl extends ServiceImpl<PerformanceMetricMapper, PerformanceMetric> implements PerformanceMetricRepository {

    @Override
    public void deleteByTenantId(String tenantId) {
        baseMapper.deleteByTenantId(tenantId);
    }
}
