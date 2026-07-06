package org.apollo.data.gateway.domain.service.api;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.application.service.api.ModelDataScopeRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ModelDataScope;
import org.apollo.data.gateway.infrastructure.mapper.ModelDataScopeMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 模型数据租户范围 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-07-03 09:20:31
 */
@Repository
public class ModelDataScopeRepositoryImpl extends ServiceImpl<ModelDataScopeMapper, ModelDataScope> implements ModelDataScopeRepository {

}
