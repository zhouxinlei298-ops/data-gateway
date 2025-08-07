package org.apollo.data.gateway.domain.repository.mapping;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.mapping.DataMapping;

/**
 * <p>
 * 数据映射规则 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface DataMappingRepository extends IService<DataMapping> {


    void deleteByTenantId(String tenantId);
}
