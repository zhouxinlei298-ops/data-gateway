package org.apollo.data.gateway.infrastructure.repository.system;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.system.DictRepository;
import org.apollo.data.gateway.infrastructure.entity.system.Dict;
import org.apollo.data.gateway.infrastructure.mapper.DictMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 数据词典 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class DictRepositoryImpl extends ServiceImpl<DictMapper, Dict> implements DictRepository {

}
