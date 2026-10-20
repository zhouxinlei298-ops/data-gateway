package org.apollo.data.gateway.domain.repository.system;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.system.SmsConfig;

/**
 * <p>
 * 短信配置 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 11:46:37
 * @see IService
 */
public interface SmsConfigRepository extends IService<SmsConfig> {

    /**
     * 查询已启用的短信配置。
     *
     * @param id 短信配置ID
     * @return 已启用配置；不存在或已禁用时返回 {@code null}
     */
    SmsConfig getEnabledById(Long id);

}
