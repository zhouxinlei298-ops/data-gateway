package org.apollo.data.gateway.domain.service.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.github.sparkzxl.signature.core.CredentialVersionState;
import com.github.sparkzxl.signature.core.LocalCsprngCredentialIssuer;
import com.github.sparkzxl.signature.core.SignatureCredentialSnapshot;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZoneId;
import java.util.Base64;

import org.apollo.data.gateway.application.service.application.IssuedApplicationSignature;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationSignatureRepository;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignature;
import org.apollo.data.gateway.infrastructure.framework.signature.ApplicationSignatureCredentialSource;
import org.apollo.data.gateway.infrastructure.framework.signature.SignatureSecretCipher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** 管理面签发、轮换、吊销、过期清理和 DB source 精确解析测试。 */
@ExtendWith(MockitoExtension.class)
class ApplicationSignatureCredentialLifecycleTest {

    @Mock
    private ApplicationSignatureRepository signatureRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Test
    void issuePersistsEncryptedVersionAndSourceResolvesIt() {
        MutableClock clock = new MutableClock();
        LocalCsprngCredentialIssuer issuer = new LocalCsprngCredentialIssuer(clock);
        SignatureSecretCipher cipher = cipher();
        ApplicationSignatureServiceImpl service = new ApplicationSignatureServiceImpl(
                signatureRepository, applicationRepository, issuer, cipher, credentialCacheEvictService());
        ApplicationSignatureCredentialSource source =
                new ApplicationSignatureCredentialSource(signatureRepository, cipher, disabledCredentialCache());
        when(applicationRepository.getByAppId("app-1")).thenReturn(new Application());
        when(signatureRepository.save(any(ApplicationSignature.class))).thenReturn(true);

        try (IssuedApplicationSignature issued = service.issue("app-1",
                Instant.now().minusSeconds(1), Instant.now().plusSeconds(3600))) {
            ArgumentCaptor<ApplicationSignature> captor =
                    ArgumentCaptor.forClass(ApplicationSignature.class);
            verify(signatureRepository).save(captor.capture());
            ApplicationSignature persisted = captor.getValue();
            assertThat(persisted.getAppSecret()).startsWith(SignatureSecretCipher.PREFIX);
            assertThat(persisted.getCredentialState()).isEqualTo(CredentialVersionState.ACTIVE.name());
            when(signatureRepository.getByAppKeyAndKeyVersion(
                    issued.getAccessKeyId(), issued.getKeyVersion())).thenReturn(persisted);
            try (SignatureCredentialSnapshot snapshot = source.resolve(
                    issued.getAccessKeyId(), String.valueOf(issued.getKeyVersion()))) {
                assertThat(snapshot).isNotNull();
                assertThat(snapshot.getSecret().getBytes())
                        .isEqualTo(issued.getSecret().getBytes());
            }
        } finally {
            cipher.close();
        }
    }

    @Test
    void rotateMarksOldRetiringAndNewActive() {
        MutableClock clock = new MutableClock();
        LocalCsprngCredentialIssuer issuer = new LocalCsprngCredentialIssuer(clock);
        SignatureSecretCipher cipher = cipher();
        ApplicationSignatureServiceImpl service = new ApplicationSignatureServiceImpl(
                signatureRepository, applicationRepository, issuer, cipher, credentialCacheEvictService());
        ApplicationSignatureCredentialSource source =
                new ApplicationSignatureCredentialSource(signatureRepository, cipher, disabledCredentialCache());
        when(applicationRepository.getByAppId("app-1")).thenReturn(new Application());
        when(signatureRepository.save(any(ApplicationSignature.class))).thenReturn(true);
        when(signatureRepository.updateById(any(ApplicationSignature.class))).thenReturn(true);

        try (IssuedApplicationSignature issued = service.issue("app-1",
                Instant.now().minusSeconds(1), Instant.now().plusSeconds(3600))) {
            ArgumentCaptor<ApplicationSignature> saveCaptor =
                    ArgumentCaptor.forClass(ApplicationSignature.class);
            verify(signatureRepository, org.mockito.Mockito.times(1)).save(saveCaptor.capture());
            ApplicationSignature old = saveCaptor.getValue();
            when(signatureRepository.getActiveByAppKey(issued.getAccessKeyId())).thenReturn(old);

            try (IssuedApplicationSignature rotated = service.rotate(issued.getAccessKeyId(),
                    Instant.now().minusSeconds(1), Instant.now().plusSeconds(7200))) {
                verify(signatureRepository, org.mockito.Mockito.times(2))
                        .save(any(ApplicationSignature.class));
                assertThat(old.getCredentialState()).isEqualTo(CredentialVersionState.RETIRING.name());
                assertThat(rotated.getKeyVersion()).isEqualTo(issued.getKeyVersion() + 1);
                assertThat(old.getAppSecret()).startsWith(SignatureSecretCipher.PREFIX);
                when(signatureRepository.getByAppKeyAndKeyVersion(
                        issued.getAccessKeyId(), issued.getKeyVersion())).thenReturn(old);
                assertThat(source.resolve(
                        issued.getAccessKeyId(), String.valueOf(issued.getKeyVersion()))).isNotNull();
            }
        } finally {
            cipher.close();
        }
    }

    @Test
    void revokeAndRetireExpiredBecomeUnresolvable() {
        MutableClock clock = new MutableClock();
        LocalCsprngCredentialIssuer issuer = new LocalCsprngCredentialIssuer(clock);
        SignatureSecretCipher cipher = cipher();
        ApplicationSignatureServiceImpl service = new ApplicationSignatureServiceImpl(
                signatureRepository, applicationRepository, issuer, cipher, credentialCacheEvictService());
        ApplicationSignatureCredentialSource source =
                new ApplicationSignatureCredentialSource(signatureRepository, cipher, disabledCredentialCache());
        when(applicationRepository.getByAppId("app-1")).thenReturn(new Application());
        when(signatureRepository.save(any(ApplicationSignature.class))).thenReturn(true);
        when(signatureRepository.updateById(any(ApplicationSignature.class))).thenReturn(true);

        try (IssuedApplicationSignature issued = service.issue("app-1",
                Instant.now().minusSeconds(1), Instant.now().plusSeconds(3600))) {
            ApplicationSignature persisted = persisted();
            persisted.setAppKey(issued.getAccessKeyId());
            persisted.setKeyVersion(issued.getKeyVersion());
            when(signatureRepository.getByAppKeyAndKeyVersion(
                    issued.getAccessKeyId(), issued.getKeyVersion())).thenReturn(persisted);
            service.revoke(issued.getAccessKeyId(), issued.getKeyVersion(), "test");
            assertThat(persisted.getCredentialState())
                    .isEqualTo(CredentialVersionState.REVOKED.name());
            assertThat(source.resolve(
                    issued.getAccessKeyId(), String.valueOf(issued.getKeyVersion()))).isNull();
        } finally {
            cipher.close();
        }
    }

    @Test
    void retireExpiredSynchronizesExpiredRegistration() {
        MutableClock clock = new MutableClock();
        LocalCsprngCredentialIssuer issuer = new LocalCsprngCredentialIssuer(clock);
        SignatureSecretCipher cipher = cipher();
        ApplicationSignatureServiceImpl service = new ApplicationSignatureServiceImpl(
                signatureRepository, applicationRepository, issuer, cipher, credentialCacheEvictService());
        when(applicationRepository.getByAppId("app-1")).thenReturn(new Application());
        when(signatureRepository.save(any(ApplicationSignature.class))).thenReturn(true);
        when(signatureRepository.updateById(any(ApplicationSignature.class))).thenReturn(true);

        try (IssuedApplicationSignature issued = service.issue("app-1",
                clock.instant().minusSeconds(1), clock.instant().plusSeconds(3600))) {
            ArgumentCaptor<ApplicationSignature> saveCaptor =
                    ArgumentCaptor.forClass(ApplicationSignature.class);
            verify(signatureRepository, org.mockito.Mockito.times(1)).save(saveCaptor.capture());
            ApplicationSignature old = saveCaptor.getValue();
            old.setCredentialState(CredentialVersionState.ACTIVE.name());
            when(signatureRepository.getActiveByAppKey(issued.getAccessKeyId())).thenReturn(old);
            service.rotate(issued.getAccessKeyId(),
                    clock.instant().minusSeconds(1), clock.instant().plusSeconds(3600));
            clock.plusSeconds(301);
            when(signatureRepository.getByAppKeyAndKeyVersion(
                    issued.getAccessKeyId(), issued.getKeyVersion())).thenReturn(old);
            assertThat(service.retireExpired(Duration.ofSeconds(300))).isEqualTo(1);
            assertThat(old.getCredentialState()).isEqualTo(CredentialVersionState.EXPIRED.name());
            assertThat(old.getAppSecret()).isNull();
        } finally {
            cipher.close();
        }
    }

    private ApplicationSignature persisted() {
        ApplicationSignature signature = new ApplicationSignature()
                .setAppId("app-1")
                .setSignType("STANDARD_SIGNATURE")
                .setSignAlgorithm("SPARK1-HMAC-SHA256")
                .setAlgorithmName("HmacSHA256")
                .setKeyVersion(1)
                .setCredentialState(CredentialVersionState.ACTIVE.name())
                .setEnabled(true)
                .setValidFrom(LocalDateTime.now(ZoneOffset.UTC))
                .setValidUntil(LocalDateTime.now(ZoneOffset.UTC).plusHours(1));
        signature.setAppSecret(SignatureSecretCipher.PREFIX
                + Base64.getEncoder().encodeToString(new byte[64]));
        return signature;
    }

    private SignatureSecretCipher cipher() {
        byte[] key = new byte[32];
        for (int index = 0; index < key.length; index++) {
            key[index] = (byte) index;
        }
        return new SignatureSecretCipher(Base64.getEncoder().encodeToString(key));
    }

    private static final class MutableClock extends Clock {
        private Instant instant = Instant.now();

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }

        private void plusSeconds(long seconds) {
            instant = instant.plusSeconds(seconds);
        }
    }

    /** T3 骨架:构造器新增失效发布依赖,测试以关闭态组件注入(行为 no-op,与现状一致)。 */
    private static org.apollo.data.gateway.infrastructure.framework.cache.CredentialCacheEvictService credentialCacheEvictService() {
        org.apollo.data.gateway.infrastructure.framework.cache.GatewayPerformanceProperties properties =
                new org.apollo.data.gateway.infrastructure.framework.cache.GatewayPerformanceProperties();
        properties.getCredentialCache().setEnabled(false);
        return new org.apollo.data.gateway.infrastructure.framework.cache.CredentialCacheEvictService(
                new org.apollo.data.gateway.infrastructure.framework.cache.SignatureCredentialCache(properties),
                org.mockito.Mockito.mock(org.springframework.data.redis.core.StringRedisTemplate.class),
                new com.fasterxml.jackson.databind.ObjectMapper());
    }

    private static org.apollo.data.gateway.infrastructure.framework.cache.SignatureCredentialCache disabledCredentialCache() {
        org.apollo.data.gateway.infrastructure.framework.cache.GatewayPerformanceProperties properties =
                new org.apollo.data.gateway.infrastructure.framework.cache.GatewayPerformanceProperties();
        properties.getCredentialCache().setEnabled(false);
        return new org.apollo.data.gateway.infrastructure.framework.cache.SignatureCredentialCache(properties);
    }
}
