package org.apollo.data.gateway.infrastructure.repository.api;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.api.ModelDataRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ModelData;
import org.apollo.data.gateway.infrastructure.mapper.ModelDataMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 模型数据 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class ModelDataRepositoryImpl extends ServiceImpl<ModelDataMapper, ModelData> implements ModelDataRepository {

}
