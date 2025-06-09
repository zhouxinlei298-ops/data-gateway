package org.apollo.data.gateway.infrastructure.repository.api;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.api.ApiModelDataRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiModelData;
import org.apollo.data.gateway.infrastructure.mapper.ApiModelDataMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * API模型数据 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class ApiModelDataRepositoryImpl extends ServiceImpl<ApiModelDataMapper, ApiModelData> implements ApiModelDataRepository {

}
