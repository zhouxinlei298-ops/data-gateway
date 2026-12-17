package org.apollo.data.gateway.infrastructure.framework.cache;

import com.github.sparkzxl.signature.core.CredentialIdentity;
import com.github.sparkzxl.signature.core.SignatureException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * 验签失败回源重验支撑（性能优化 T3，方案 4.2.1 第 5 点）。
 * <p>
 * pushData 零不一致约束下的补偿：改密过渡期内，缓存命中的旧凭据对新密钥请求验签失败
 * 时，逐出本地条目并重验一次（重验路径与现状直查一致），请求不失败，代价仅偶发一次查库。
 * 只重验一次、无循环；第二次仍失败按第一次（原始）异常语义拒绝。
 * <p>
 * 攻击面：现状每个请求（无论成败）都查库，T3 后仅"缓存命中且验签失败"查库——失败驱动
 * 查询严格少于现状，不新增攻击面（安全评审材料 Q4）。
 * <p>
 * 开关关闭（骨架态）时直接抛原异常：行为与现状逐字节一致。
 *
 * @author zhouxinlei
 * @since 2026-12-12
 */
@Slf4j
@Component
public class CredentialReverifySupport {

    private final SignatureCredentialCache credentialCache;

    public CredentialReverifySupport(SignatureCredentialCache credentialCache) {
        this.credentialCache = credentialCache;
    }

    /**
     * 验签失败且凭据来自本地缓存命中时：逐出该键并重验一次。
     *
     * @param verifyCall 重验执行体（与首次验签完全相同的调用）
     * @param appKey     请求匹配应用配置的 AK（签名身份校验要求其与签名身份一致）
     * @param keyVersion 请求携带的密钥版本
     * @param original   首次验签原始异常
     * @return 重验成功时的认证身份
     * @throws SignatureException 未触发重验（开关关闭/缓存未命中）或重验仍失败时，抛原始异常
     */
    public CredentialIdentity reverifyOnFailure(Supplier<CredentialIdentity> verifyCall,
            String appKey, String keyVersion, SignatureException original) throws SignatureException {
        if (!credentialCache.isEnabled()) {
            throw original;
        }
        String key = credentialCache.keyOf(appKey, keyVersion);
        if (credentialCache.peek(key) == null) {
            // 未命中过缓存（loader 直查的失败）：失败与缓存无关，按原语义拒绝
            throw original;
        }
        credentialCache.invalidate(appKey, keyVersion);
        log.debug("凭据缓存命中但验签失败，已逐出并回源重验: {}", key);
        try {
            return verifyCall.get();
        } catch (RuntimeException secondFailure) {
            // 重验仍失败（SignatureException 亦为 RuntimeException 子类）：按原始异常语义拒绝（无循环重试）
            throw original;
        }
    }
}
