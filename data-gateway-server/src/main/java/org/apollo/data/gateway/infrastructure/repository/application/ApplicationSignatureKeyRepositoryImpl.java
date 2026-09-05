package org.apollo.data.gateway.infrastructure.repository.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.application.ApplicationSignatureKeyRepository;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignatureKey;
import org.apollo.data.gateway.infrastructure.mapper.ApplicationSignatureKeyMapper;
import org.apollo.data.gateway.infrastructure.framework.signature.SignatureKeyStatus;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 应用签名密钥 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-09-05 15:21:45
 */
@Repository
public class ApplicationSignatureKeyRepositoryImpl extends ServiceImpl<ApplicationSignatureKeyMapper, ApplicationSignatureKey> implements ApplicationSignatureKeyRepository {

    @Override
    public ApplicationSignatureKey findVerifiableKey(String appId, Integer keyVersion, LocalDateTime now) {
        ApplicationSignatureKey key = getOne(new LambdaQueryWrapper<ApplicationSignatureKey>()
                .eq(ApplicationSignatureKey::getAppId, appId)
                .eq(ApplicationSignatureKey::getKeyVersion, keyVersion)
                .in(ApplicationSignatureKey::getStatus, List.of(
                        SignatureKeyStatus.ACTIVE.name(),
                        SignatureKeyStatus.ROTATING.name()))
                .last("limit 1"));
        if (key == null) {
            return null;
        }
        boolean notYetActive = key.getActivatedAt() != null && now.isBefore(key.getActivatedAt());
        boolean alreadyExpired = key.getExpiredAt() != null && !now.isBefore(key.getExpiredAt());
        return notYetActive || alreadyExpired ? null : key;
    }
}
