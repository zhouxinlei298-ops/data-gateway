package org.apollo.data.gateway.domain.repository.system;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.system.SmsTemplate;

/**
 * <p>
 * 短信模板配置 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 11:46:37
 * @see IService
 */
public interface SmsTemplateRepository extends IService<SmsTemplate> {

    /**
     * 根据短信配置和业务模板编码查询已启用模板。
     *
     * @param smsConfigId 短信配置ID
     * @param templateCode 业务模板编码
     * @return 已启用模板；不存在或已禁用时返回 {@code null}
     */
    SmsTemplate getEnabledByConfigIdAndTemplateCode(Long smsConfigId, String templateCode);

}
