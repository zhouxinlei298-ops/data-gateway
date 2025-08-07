package org.apollo.data.gateway.domain.repository.mapping;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;

import java.util.List;

/**
 * <p>
 * 字段映射关系表 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface FieldMappingRepository extends IService<FieldMapping> {

    /**
     * 根据映射id查询字段字段映射关系列表
     *
     * @param mappingId 映射id
     * @return List<FieldMapping>
     */
    List<FieldMapping> listByMappingId(Long mappingId);

    /**
     * 删除字段映射缓存
     *
     * @param mappingId 映射id
     */
    void clearFieldMappingCache(Long mappingId);

    void deleteByTenantId(String tenantId);
}
