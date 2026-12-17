package org.apollo.data.gateway.domain.repository.mapping;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;

import java.util.Collection;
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
     * 根据映射id查询字段映射关系列表
     *
     * @param mappingId 映射id
     * @return List<FieldMapping>
     */
    List<FieldMapping> listByMappingId(Long mappingId);

    /**
     * 根据映射id集合批量查询字段映射关系列表，并完成与
     * {@link #listByMappingId(Long)} 一致的字段实体、值映射与通用规则装配。
     * 不走单条缓存，读取即时库内数据。
     *
     * @param mappingIds 映射id集合
     * @return List<FieldMapping>
     */
    List<FieldMapping> listByMappingIds(Collection<Long> mappingIds);

    /**
     * 删除字段映射缓存
     *
     * @param mappingId 映射id
     */
    void clearFieldMappingCache(Long mappingId);

    /**
     * 删除租户下的字段映射关系
     *
     * @param tenantId 租户id
     */
    void deleteByTenantId(String tenantId);

}
