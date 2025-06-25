package org.apollo.data.gateway.infrastructure.repository.system;

import org.apollo.data.gateway.infrastructure.entity.system.MetaDataField;
import org.apollo.data.gateway.infrastructure.mapper.MetaDataFieldMapper;
import org.apollo.data.gateway.domain.repository.system.MetaDataFieldRepository;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 元数据字段 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-25
 */
@Repository
public class MetaDataFieldRepositoryImpl extends ServiceImpl<MetaDataFieldMapper, MetaDataField> implements MetaDataFieldRepository {

}
