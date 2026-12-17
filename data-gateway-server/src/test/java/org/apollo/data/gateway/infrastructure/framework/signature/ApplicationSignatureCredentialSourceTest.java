package org.apollo.data.gateway.infrastructure.framework.signature;

import com.github.sparkzxl.signature.core.CredentialVersionState;
import com.github.sparkzxl.signature.core.SignatureCredentialSnapshot;
import java.time.Instant;
import org.apollo.data.gateway.domain.repository.application.ApplicationSignatureRepository;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignature;
import org.apollo.data.gateway.infrastructure.framework.cache.GatewayPerformanceProperties;
import org.apollo.data.gateway.infrastructure.framework.cache.SignatureCredentialCache;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 凭据来源缓存接入测试（性能优化 T3）。
 * <p>
 * 验收项：开关关闭直查（现状行为）、启用后命中免查库、null 不缓存、快照可用。
 *
 * @author zhouxinlei
 * @since 2026-12-12
 */
class ApplicationSignatureCredentialSourceTest {

    private static final String PLAIN_SECRET = "01234567890123456789012345678901";

    private ApplicationSignature activeSignature() {
        // descriptor 校验要求 validFrom < validUntil(EPOCH 语义视为非法窗口,真实数据必有窗口)
        return new ApplicationSignature()
                .setAppId("app-1")
                .setAppSecret(PLAIN_SECRET)
                .setCredentialState(CredentialVersionState.ACTIVE.name())
                .setEnabled(true)
                .setValidFrom(java.time.LocalDateTime.ofInstant(Instant.now().minusSeconds(3600), java.time.ZoneOffset.UTC))
                .setValidUntil(java.time.LocalDateTime.ofInstant(Instant.now().plusSeconds(3600), java.time.ZoneOffset.UTC));
    }

    @Test
    void disabledSwitchQueriesRepositoryOnEveryResolve() {
        ApplicationSignatureRepository repository = mock(ApplicationSignatureRepository.class);
        when(repository.getByAppKeyAndKeyVersion("ak-1", 1)).thenReturn(activeSignature());
        GatewayPerformanceProperties properties = new GatewayPerformanceProperties();
        properties.getCredentialCache().setEnabled(false);
        SignatureCredentialCache cache = new SignatureCredentialCache(properties);
        ApplicationSignatureCredentialSource source =
                new ApplicationSignatureCredentialSource(repository, mock(SignatureSecretCipher.class), cache);

        SignatureCredentialSnapshot first = source.resolve("ak-1", "1");
        SignatureCredentialSnapshot second = source.resolve("ak-1", "1");

        // 开关关闭：每次 resolve 都直查库（现状行为），缓存不参与
        verify(repository, times(2)).getByAppKeyAndKeyVersion("ak-1", 1);
        assertThat(first).isNotNull();
        assertThat(first.getSecret().getBytes()).isEqualTo(PLAIN_SECRET.getBytes());
        assertThat(second).isNotNull();
    }

    @Test
    void enabledSwitchLoadsRepositoryOnceOnHit() {
        ApplicationSignatureRepository repository = mock(ApplicationSignatureRepository.class);
        when(repository.getByAppKeyAndKeyVersion("ak-1", 1)).thenReturn(activeSignature());
        GatewayPerformanceProperties properties = new GatewayPerformanceProperties();
        properties.getCredentialCache().setEnabled(true);
        SignatureCredentialCache cache = new SignatureCredentialCache(properties);
        ApplicationSignatureCredentialSource source =
                new ApplicationSignatureCredentialSource(repository, mock(SignatureSecretCipher.class), cache);

        SignatureCredentialSnapshot first = source.resolve("ak-1", "1");
        SignatureCredentialSnapshot second = source.resolve("ak-1", "1");

        verify(repository, times(1)).getByAppKeyAndKeyVersion("ak-1", 1);
        assertThat(first).isNotNull();
        assertThat(second).isNotNull();
        // 命中重建的一次性快照在关闭前 secret 可用，且快照关闭不影响缓存副本
        assertThat(first.getSecret().getBytes()).isEqualTo(PLAIN_SECRET.getBytes());
        first.close();
        assertThat(second.getSecret().getBytes()).isEqualTo(PLAIN_SECRET.getBytes());
    }

    @Test
    void enabledRepositoryNullIsNotCached() {
        ApplicationSignatureRepository repository = mock(ApplicationSignatureRepository.class);
        when(repository.getByAppKeyAndKeyVersion("gone-ak", 1)).thenReturn(null);
        GatewayPerformanceProperties properties = new GatewayPerformanceProperties();
        properties.getCredentialCache().setEnabled(true);
        SignatureCredentialCache cache = new SignatureCredentialCache(properties);
        ApplicationSignatureCredentialSource source =
                new ApplicationSignatureCredentialSource(repository, mock(SignatureSecretCipher.class), cache);

        assertThat(source.resolve("gone-ak", "1")).isNull();
        assertThat(source.resolve("gone-ak", "1")).isNull();
        // null 不入库：每次都回源（失败可见路径与现状一致）
        verify(repository, times(2)).getByAppKeyAndKeyVersion("gone-ak", 1);
    }

    @Test
    void invalidKeyVersionRejectedBeforeAnyLookup() {
        ApplicationSignatureRepository repository = mock(ApplicationSignatureRepository.class);
        GatewayPerformanceProperties properties = new GatewayPerformanceProperties();
        properties.getCredentialCache().setEnabled(true);
        SignatureCredentialCache cache = new SignatureCredentialCache(properties);
        ApplicationSignatureCredentialSource source =
                new ApplicationSignatureCredentialSource(repository, mock(SignatureSecretCipher.class), cache);

        assertThat(source.resolve("ak-1", "0")).isNull();
        assertThat(source.resolve("ak-1", "not-a-number")).isNull();
        verify(repository, times(0)).getByAppKeyAndKeyVersion(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyInt());
    }
}
