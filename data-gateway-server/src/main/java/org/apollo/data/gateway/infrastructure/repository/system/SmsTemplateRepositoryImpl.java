package org.apollo.data.gateway.infrastructure.repository.system;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.system.SmsTemplateRepository;
import org.apollo.data.gateway.infrastructure.entity.system.SmsTemplate;
import org.apollo.data.gateway.infrastructure.mapper.SmsTemplateMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 短信模板配置 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 11:46:37
 * @see ServiceImpl
 */
@Repository
public class SmsTemplateRepositoryImpl extends ServiceImpl<SmsTemplateMapper, SmsTemplate>
        implements SmsTemplateRepository {

    /**
     * {@inheritDoc}
     */
    @Override
    public SmsTemplate getEnabledByConfigIdAndTemplateCode(Long smsConfigId, String templateCode) {
        return getOne(new LambdaQueryWrapper<SmsTemplate>().eq(SmsTemplate::getSmsConfigId, smsConfigId)
            .eq(SmsTemplate::getTemplateCode, templateCode)
            .eq(SmsTemplate::getStatus, true)
            .last("limit 1"));
    }

}
