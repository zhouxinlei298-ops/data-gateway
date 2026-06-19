package org.apollo.data.gateway.infrastructure.repository.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.api.ApiModelRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiModelInfo;
import org.apollo.data.gateway.infrastructure.mapper.ApiModelMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * API模型 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class ApiModelRepositoryImpl extends ServiceImpl<ApiModelMapper, ApiModelInfo> implements ApiModelRepository {

    @Override
    public ApiModelInfo getByCode(String type, String modelCode) {
        LambdaQueryWrapper<ApiModelInfo> wrapper = new LambdaQueryWrapper<ApiModelInfo>()
                .eq(ApiModelInfo::getCode, modelCode)
                .last("limit 1");
        if (type != null) {
            wrapper.eq(ApiModelInfo::getType, type);
        }
        return baseMapper.selectOne(wrapper);
    }
}
