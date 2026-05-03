package org.apollo.data.gateway.domain.repository.mapping;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.mapping.ValueMapping;

import java.util.Map;

/**
 * 值映射规则组 仓储接口
 *
 * @author zhouxinlei
 * @since 2026-05-03
 */
public interface ValueMappingRepository extends IService<ValueMapping> {

    /**
     * 根据编码获取值映射规则
     *
     * @param mappingCode 映射编码
     * @return ValueMapping
     */
    ValueMapping getByCode(String mappingCode);

    /**
     * 根据ID获取值映射 Map（sourceValue → targetValue），带缓存
     *
     * @param valueMappingId 值映射规则ID
     * @return sourceValue → targetValue 的映射Map
     */
    Map<String, String> getValueMappingMap(Long valueMappingId);

    /**
     * 清除值映射缓存
     *
     * @param valueMappingId 值映射规则ID
     */
    void clearValueMappingCache(Long valueMappingId);
}
