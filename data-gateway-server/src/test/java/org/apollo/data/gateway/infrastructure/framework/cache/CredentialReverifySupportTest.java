package org.apollo.data.gateway.infrastructure.framework.cache;

import com.github.sparkzxl.signature.core.CredentialIdentity;
import com.github.sparkzxl.signature.core.CredentialVersionState;
import com.github.sparkzxl.signature.core.SignatureError;
import com.github.sparkzxl.signature.core.SignatureException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 验签失败回源重验支撑测试（性能优化 T3）。
 * <p>
 * 验收项：缓存命中失败→逐出+重验成功（改密自愈，请求不失败）；缓存未命中失败不重验
 * （现状语义）；只重验一次，第二次失败按原始异常拒绝；开关关闭行为与现状一致。
 *
 * @author zhouxinlei
 * @since 2026-12-12
 */
class CredentialReverifySupportTest {

    private static final byte[] SECRET_32 = "01234567890123456789012345678901".getBytes();

    private static void fillCache(SignatureCredentialCache cache) {
        cache.get("ak-1:1", k -> new CachedCredential("app-1", "ak-1", "1",
                Instant.EPOCH, Instant.EPOCH.plusSeconds(3600), CredentialVersionState.ACTIVE, SECRET_32));
    }

    private static CredentialIdentity identity() {
        return new CredentialIdentity("ak-1", "app-1", "1");
    }

    @Test
    void cacheHitFailureEvictsAndReturnsReverifiedIdentity() {
        GatewayPerformanceProperties properties = new GatewayPerformanceProperties();
        properties.getCredentialCache().setEnabled(true);
        SignatureCredentialCache cache = new SignatureCredentialCache(properties);
        fillCache(cache);
        CredentialReverifySupport support = new CredentialReverifySupport(cache);
        // supplier 语义 = 重验执行体（仅执行重验；首次失败由调用方 verify 的 catch 捕获后进入本方法）
        AtomicInteger reverifyCalls = new AtomicInteger();

        CredentialIdentity result = support.reverifyOnFailure(() -> {
            reverifyCalls.incrementAndGet();
            return identity();
        }, "ak-1", "1", new SignatureException(SignatureError.SIGNATURE_MISMATCH));

        // 重验成功返回身份；本地条目已被逐出（下次 resolve 走 loader 直查新值）
        assertThat(result).isNotNull();
        assertThat(reverifyCalls.get()).isEqualTo(1);
        assertThat(cache.peek("ak-1:1")).isNull();
    }

    @Test
    void cacheMissFailureRejectsWithoutReverify() {
        GatewayPerformanceProperties properties = new GatewayPerformanceProperties();
        properties.getCredentialCache().setEnabled(true);
        SignatureCredentialCache cache = new SignatureCredentialCache(properties);
        CredentialReverifySupport support = new CredentialReverifySupport(cache);
        SignatureException original = new SignatureException(SignatureError.SIGNATURE_MISMATCH);
        AtomicInteger attempts = new AtomicInteger();

        assertThatThrownBy(() -> support.reverifyOnFailure(() -> {
            attempts.incrementAndGet();
            throw new SignatureException(SignatureError.SIGNATURE_MISMATCH);
        }, "ak-1", "1", original))
                .isSameAs(original);
        assertThat(attempts.get()).isEqualTo(0);
    }

    @Test
    void secondFailureRejectsWithOriginalException() {
        GatewayPerformanceProperties properties = new GatewayPerformanceProperties();
        properties.getCredentialCache().setEnabled(true);
        SignatureCredentialCache cache = new SignatureCredentialCache(properties);
        fillCache(cache);
        CredentialReverifySupport support = new CredentialReverifySupport(cache);
        SignatureException original = new SignatureException(SignatureError.SIGNATURE_MISMATCH);
        AtomicInteger attempts = new AtomicInteger();

        assertThatThrownBy(() -> support.reverifyOnFailure(() -> {
            attempts.incrementAndGet();
            throw new SignatureException(SignatureError.SIGNATURE_MISMATCH);
        }, "ak-1", "1", original))
                .isSameAs(original);
        // 只重验一次：原失败 1 次 + 重验 1 次
        assertThat(attempts.get()).isEqualTo(1);
    }

    @Test
    void disabledSwitchRejectsWithoutTouchingCache() {
        GatewayPerformanceProperties properties = new GatewayPerformanceProperties();
        properties.getCredentialCache().setEnabled(false);
        SignatureCredentialCache cache = new SignatureCredentialCache(properties);
        CredentialReverifySupport support = new CredentialReverifySupport(cache);
        SignatureException original = new SignatureException(SignatureError.SIGNATURE_MISMATCH);
        AtomicInteger attempts = new AtomicInteger();

        assertThatThrownBy(() -> support.reverifyOnFailure(() -> {
            attempts.incrementAndGet();
            return identity();
        }, "ak-1", "1", original))
                .isSameAs(original);
        assertThat(attempts.get()).isEqualTo(0);
    }
}
