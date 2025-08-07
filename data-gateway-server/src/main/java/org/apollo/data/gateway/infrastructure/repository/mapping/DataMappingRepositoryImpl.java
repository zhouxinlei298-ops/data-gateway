package org.apollo.data.gateway.infrastructure.repository.mapping;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.mapping.DataMappingRepository;
import org.apollo.data.gateway.infrastructure.entity.mapping.DataMapping;
import org.apollo.data.gateway.infrastructure.mapper.DataMappingMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 数据映射规则 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class DataMappingRepositoryImpl extends ServiceImpl<DataMappingMapper, DataMapping> implements DataMappingRepository {

    @Override
    public void deleteByTenantId(String tenantId) {
        baseMapper.deleteByTenantId(tenantId);
    }
}
