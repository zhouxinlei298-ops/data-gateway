package org.apollo.data.gateway.infrastructure.repository.system;

import org.apollo.data.gateway.infrastructure.entity.system.MetaData;
import org.apollo.data.gateway.infrastructure.mapper.MetaDataMapper;
import org.apollo.data.gateway.domain.repository.system.MetaDataRepository;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 元数据 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-25
 */
@Repository
public class MetaDataRepositoryImpl extends ServiceImpl<MetaDataMapper, MetaData> implements MetaDataRepository {

}
