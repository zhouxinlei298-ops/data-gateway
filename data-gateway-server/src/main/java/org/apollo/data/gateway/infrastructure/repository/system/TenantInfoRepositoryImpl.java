package org.apollo.data.gateway.infrastructure.repository.system;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.system.TenantInfoRepository;
import org.apollo.data.gateway.infrastructure.entity.system.TenantInfo;
import org.apollo.data.gateway.infrastructure.mapper.TenantInfoMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 租户信息 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class TenantInfoRepositoryImpl extends ServiceImpl<TenantInfoMapper, TenantInfo> implements TenantInfoRepository {

}
