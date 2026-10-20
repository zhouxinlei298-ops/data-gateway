package org.apollo.data.gateway.infrastructure.repository.system;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.system.SmsConfigRepository;
import org.apollo.data.gateway.infrastructure.entity.system.SmsConfig;
import org.apollo.data.gateway.infrastructure.mapper.SmsConfigMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 短信配置 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 11:46:37
 * @see ServiceImpl
 */
@Repository
public class SmsConfigRepositoryImpl extends ServiceImpl<SmsConfigMapper, SmsConfig> implements SmsConfigRepository {

    /**
     * {@inheritDoc}
     */
    @Override
    public SmsConfig getEnabledById(Long id) {
        return getOne(new LambdaQueryWrapper<SmsConfig>().eq(SmsConfig::getId, id)
            .eq(SmsConfig::getStatus, true)
            .last("limit 1"));
    }

}
