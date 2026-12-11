package org.apollo.data.gateway.infrastructure.repository.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.domain.repository.api.ModelRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Model;
import org.apollo.data.gateway.infrastructure.mapper.ModelMapper;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * <p>
 * 模型 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class ModelRepositoryImpl extends ServiceImpl<ModelMapper, Model> implements ModelRepository {

    @Override
    public Model getByCode(String type, String modelCode) {
        LambdaQueryWrapper<Model> wrapper = new LambdaQueryWrapper<Model>()
                .eq(Model::getCode, modelCode)
                .last("limit 1");
        if (type != null) {
            wrapper.eq(Model::getType, type);
        }
        return baseMapper.selectOne(wrapper);
    }

    @Override
    public List<Model> listByCodes(Collection<String> modelCodes) {
        if (CollectionUtils.isEmpty(modelCodes)) {
            return Collections.emptyList();
        }
        return list(new LambdaQueryWrapper<Model>().in(Model::getCode, modelCodes));
    }
}
