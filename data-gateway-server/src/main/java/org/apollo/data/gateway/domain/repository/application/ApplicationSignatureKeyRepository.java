package org.apollo.data.gateway.domain.repository.application;

import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignatureKey;
import com.baomidou.mybatisplus.extension.service.IService;

import java.time.LocalDateTime;

/**
 * <p>
 * 应用签名密钥 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-09-05 15:21:45
 */
public interface ApplicationSignatureKeyRepository extends IService<ApplicationSignatureKey> {

    /**
     * 查询指定版本当前仍可验签的密钥。
     *
     * @param appId 应用ID
     * @param keyVersion 密钥版本
     * @param now 当前时间
     * @return ACTIVE 或重叠窗口内的 ROTATING 密钥
     */
    ApplicationSignatureKey findVerifiableKey(String appId, Integer keyVersion, LocalDateTime now);

}
