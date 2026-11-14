package org.apollo.data.gateway.infrastructure.framework.signature;

import com.github.sparkzxl.signature.core.CredentialVersionState;
import com.github.sparkzxl.signature.core.SignatureCredentialDescriptor;
import com.github.sparkzxl.signature.core.SignatureCredentialSnapshot;
import com.github.sparkzxl.signature.core.SignatureCredentialSource;
import com.github.sparkzxl.signature.core.SignatureProfile;
import com.github.sparkzxl.signature.core.SignatureSecretMaterial;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;

import org.apollo.data.gateway.domain.repository.application.ApplicationSignatureRepository;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignature;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 从 sys_application_signature 精确按 (AK,keyVersion) 解析签名凭据。
 *
 * @author zhouxinlei
 * @since 2026-11-13
 */
@Component
public class ApplicationSignatureCredentialSource implements SignatureCredentialSource {
    private final ApplicationSignatureRepository repository;
    private final SignatureSecretCipher cipher;

    /**
     * 创建 DB-backed 签名凭据来源。
     *
     * @param repository 版本化凭据仓储
     * @param cipher secret 解密器
     */
    public ApplicationSignatureCredentialSource(
            ApplicationSignatureRepository repository, SignatureSecretCipher cipher) {
        this.repository = repository;
        this.cipher = cipher;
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
            SignatureCredentialDescriptor descriptor = new SignatureCredentialDescriptor(
                    accessKeyId,
                    signature.getAppId(),
                    keyVersion,
                    true,
                    toInstant(signature.getValidFrom()),
                    toInstant(signature.getValidUntil()),
                    0L,
                    "DATA_GATEWAY_DB",
                    SignatureProfile.SCHEME,
                    state);
            return new SignatureCredentialSnapshot(descriptor, new SignatureSecretMaterial(secret));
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
