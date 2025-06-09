package org.apollo.data.gateway.infrastructure.repository.mapping;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.mapper.FieldMappingMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 字段映射关系表 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class FieldMappingRepositoryImpl extends ServiceImpl<FieldMappingMapper, FieldMapping> implements FieldMappingRepository {

}
