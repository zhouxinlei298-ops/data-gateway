package org.apollo.data.gateway.infrastructure.repository.system;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.system.DictGroupRepository;
import org.apollo.data.gateway.infrastructure.entity.system.DictGroup;
import org.apollo.data.gateway.infrastructure.mapper.DictGroupMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 字典类型分组 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class DictGroupRepositoryImpl extends ServiceImpl<DictGroupMapper, DictGroup> implements DictGroupRepository {

}
