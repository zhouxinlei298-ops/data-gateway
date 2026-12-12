package org.apollo.data.gateway.infrastructure.framework.signature;

import com.github.sparkzxl.signature.core.CredentialVersionState;
import com.github.sparkzxl.signature.core.SignatureCredentialSnapshot;
import com.github.sparkzxl.signature.core.SignatureCredentialSource;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;

import org.apollo.data.gateway.domain.repository.application.ApplicationSignatureRepository;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignature;
import org.apollo.data.gateway.infrastructure.framework.cache.CachedCredential;
import org.apollo.data.gateway.infrastructure.framework.cache.GatewayPerformanceProperties;
import org.apollo.data.gateway.infrastructure.framework.cache.SignatureCredentialCache;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 从 sys_application_signature 精确按 (AK,keyVersion) 解析签名凭据。
 * <p>
 * 性能优化 T3（方案 4.2.1）：开关 {@code data-gateway.performance.credential-cache.enabled}
 * 启用后经 {@link SignatureCredentialCache} loading 单飞读取（命中免查库）；关闭（骨架态
 * 默认）时直查库，行为与现状逐字节一致。缓存条目为私有副本持有者
 * {@link CachedCredential}，命中时克隆重建一次性快照；逐出由 removalListener 清零。
 *
 * @author zhouxinlei
 * @since 2026-11-13
 */
@Component
public class ApplicationSignatureCredentialSource implements SignatureCredentialSource {
    private final ApplicationSignatureRepository repository;
    private final SignatureSecretCipher cipher;
    private final SignatureCredentialCache credentialCache;

    /**
     * 创建 DB-backed 签名凭据来源。
     *
     * @param repository 版本化凭据仓储
     * @param cipher secret 解密器
     * @param credentialCache 凭据本地缓存（骨架态开关默认关闭）
     */
    public ApplicationSignatureCredentialSource(
            ApplicationSignatureRepository repository, SignatureSecretCipher cipher,
            SignatureCredentialCache credentialCache) {
        this.repository = repository;
        this.cipher = cipher;
        this.credentialCache = credentialCache;
    }

    @Override
    /** {@inheritDoc} */
    public int priority() {
        return 0;
    }

    @Override
    /** {@inheritDoc} */
    public SignatureCredentialSnapshot resolve(String accessKeyId, String keyVersion) {
        if (!StringUtils.hasText(accessKeyId) || keyVersion == null
                || !keyVersion.matches("[1-9][0-9]{0,9}")) {
            return null;
        }
        if (!credentialCache.isEnabled()) {
            // 骨架态：直查库，行为与现状逐字节一致
            CachedCredential resolved = resolveFromDb(accessKeyId, keyVersion);
            return resolved == null ? null : resolved.toSnapshot();
        }
        // loading 单飞：同键并发 miss 仅一个请求回源，loader 返回 null 不缓存
        CachedCredential cached = credentialCache.get(
                credentialCache.keyOf(accessKeyId, keyVersion),
                ignored -> resolveFromDb(accessKeyId, keyVersion));
        return cached == null ? null : cached.toSnapshot();
    }

    /**
     * 现状 DB 解析逻辑（快照字段抽取为缓存条目构造；解密产物即用即清，仅存入条目私有副本）。
     */
    private CachedCredential resolveFromDb(String accessKeyId, String keyVersion) {
        ApplicationSignature signature =
                repository.getByAppKeyAndKeyVersion(accessKeyId, Integer.valueOf(keyVersion));
        if (signature == null || !Boolean.TRUE.equals(signature.getEnabled())
                || signature.getAppSecret() == null
                || CredentialVersionState.REVOKED.name().equals(signature.getCredentialState())
                || CredentialVersionState.EXPIRED.name().equals(signature.getCredentialState())) {
            return null;
        }
        byte[] secret = encrypted(signature.getAppSecret())
                ? cipher.decrypt(signature.getAppSecret())
                : signature.getAppSecret().getBytes(StandardCharsets.UTF_8);
        // 新管理面写入必须带 PREFIX；该分支仅兼容存量手工登记，迁移后应移除。
        try {
            if (secret.length < 32) {
                return null;
            }
            CredentialVersionState state = credentialState(signature.getCredentialState());
            if (state == null) {
                return null;
            }
            return new CachedCredential(
                    signature.getAppId(),
                    accessKeyId,
                    keyVersion,
                    toInstant(signature.getValidFrom()),
                    toInstant(signature.getValidUntil()),
                    state,
                    secret);
        } finally {
            Arrays.fill(secret, (byte) 0);
        }
    }

    /** 判断存储值是否为新版 AES-GCM 格式。 */
    private static boolean encrypted(String value) {
        return value.startsWith(SignatureSecretCipher.PREFIX);
    }

    /** 解析登记状态，非法状态 fail-closed。 */
    private static CredentialVersionState credentialState(String value) {
        try {
            return CredentialVersionState.valueOf(value == null
                    ? CredentialVersionState.ACTIVE.name() : value);
        } catch (IllegalArgumentException error) {
            return null;
        }
    }

    /** 将数据库 UTC 时间转为协议时间。 */
    private static java.time.Instant toInstant(LocalDateTime value) {
        return value == null ? java.time.Instant.EPOCH : value.toInstant(ZoneOffset.UTC);
    }
}
