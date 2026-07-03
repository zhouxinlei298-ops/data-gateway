package org.apollo.data.gateway.domain.service.api;

import org.apollo.data.gateway.infrastructure.entity.api.ModelScope;
import org.apollo.data.gateway.infrastructure.mapper.ModelScopeMapper;
import org.apollo.data.gateway.application.service.api.ModelScopeRepository;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 模型租户范围 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-07-03 09:20:31
 */
@Repository
public class ModelScopeRepositoryImpl extends ServiceImpl<ModelScopeMapper, ModelScope> implements ModelScopeRepository {

}
