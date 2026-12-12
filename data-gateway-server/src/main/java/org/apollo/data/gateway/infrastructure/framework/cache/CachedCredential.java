package org.apollo.data.gateway.infrastructure.framework.cache;

import com.github.sparkzxl.signature.core.CredentialVersionState;
import com.github.sparkzxl.signature.core.SignatureCredentialDescriptor;
import com.github.sparkzxl.signature.core.SignatureCredentialSnapshot;
import com.github.sparkzxl.signature.core.SignatureSecretMaterial;
import com.github.sparkzxl.signature.core.SignatureProfile;

import java.time.Instant;
import java.util.Arrays;

/**
 * 凭据本地缓存的条目持有者（性能优化 T3，方案 4.2.1 / 安全评审材料 3.1 节）。
 * <p>
 * 不可缓存 {@code SignatureCredentialSnapshot} 实例本身——sparkzxl 组合解析器返回快照后
 * 会立即 close（Material 清零并拒绝后续访问），因此缓存保存"描述符元数据 + 私有 secret
 * 副本"，命中时每次克隆重建一次性快照交给解析器（临时副本由解析器现有机制即用即清）。
 * <p>
 * 清零语义：本类是私有副本的唯一所有者，{@link #wipe()} 在 Caffeine removalListener 中
 * 执行，覆盖过期、显式逐出、容量淘汰全部移除路径；对象被 GC 前副本字节必为全零。
 *
 * @author zhouxinlei
 * @since 2026-12-12
 */
public final class CachedCredential {

    private final String appId;
    private final String accessKeyId;
    private final String keyVersion;
    private final Instant validFrom;
    private final Instant validUntil;
    private final CredentialVersionState state;
    /** 私有 secret 明文副本（构造时克隆，唯一所有者为本条目）。 */
    private final byte[] secret;

    public CachedCredential(String appId, String accessKeyId, String keyVersion,
            Instant validFrom, Instant validUntil, CredentialVersionState state, byte[] secretSource) {
        this.appId = appId;
        this.accessKeyId = accessKeyId;
        this.keyVersion = keyVersion;
        this.validFrom = validFrom;
        this.validUntil = validUntil;
        this.state = state;
        this.secret = secretSource.clone();
    }

    /** 以私有副本的克隆重建一次性快照；快照关闭后仅影响本次克隆，缓存副本不受影响。 */
    public SignatureCredentialSnapshot toSnapshot() {
        SignatureCredentialDescriptor descriptor = new SignatureCredentialDescriptor(
                accessKeyId, appId, keyVersion, true, validFrom, validUntil,
                0L, "DATA_GATEWAY_DB", SignatureProfile.SCHEME, state);
        return new SignatureCredentialSnapshot(descriptor, new SignatureSecretMaterial(this.secret.clone()));
    }

    public String getAppId() {
        return appId;
    }

    /** 逐出清零：removalListener 调用，覆盖全部移除路径。 */
    public void wipe() {
        Arrays.fill(secret, (byte) 0);
    }

    /** 副本是否已全零（逐出清零断言用）。 */
    public boolean isWiped() {
        for (byte b : secret) {
            if (b != 0) {
                return false;
            }
        }
        return true;
    }
}
