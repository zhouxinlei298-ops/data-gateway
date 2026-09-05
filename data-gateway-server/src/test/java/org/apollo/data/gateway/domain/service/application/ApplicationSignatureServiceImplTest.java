package org.apollo.data.gateway.domain.service.application;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationSignatureVO;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationSignatureKeyRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationSignatureRepository;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignature;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignatureKey;
import org.apollo.data.gateway.infrastructure.framework.signature.SignatureKeyStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link ApplicationSignatureServiceImpl} 单元测试。
 */
@ExtendWith(MockitoExtension.class)
class ApplicationSignatureServiceImplTest {

    private static final String APP_ID = "signature-app";

    private static final String SECRET = "0123456789abcdef0123456789abcdef";

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private ApplicationSignatureRepository applicationSignatureRepository;

    @Mock
    private ApplicationSignatureKeyRepository applicationSignatureKeyRepository;

    @Mock
    private Clock clock;

    @InjectMocks
    private ApplicationSignatureServiceImpl applicationSignatureService;

    @Captor
    private ArgumentCaptor<ApplicationSignature> signatureCaptor;

    @Captor
    private ArgumentCaptor<ApplicationSignatureKey> signatureKeyCaptor;

    @BeforeEach
    void setUp() {
        org.mockito.Mockito.lenient().when(clock.instant()).thenReturn(Instant.EPOCH);
        org.mockito.Mockito.lenient().when(clock.getZone()).thenReturn(ZoneOffset.UTC);
    }

    /**
     * 验证合法配置会清理旧协议开关并落库。
     */
    @Test
    void saveNormalizesLegacySwitchesAndPersistsValidConfiguration() {
        when(applicationRepository.getByAppId(APP_ID)).thenReturn(new Application());
        when(applicationSignatureRepository.count(any())).thenReturn(0L);
        when(applicationSignatureRepository.save(any(ApplicationSignature.class))).thenReturn(true);
        when(applicationSignatureKeyRepository.save(any(ApplicationSignatureKey.class))).thenReturn(true);

        assertThat(applicationSignatureService.save(validSaveDTO())).isTrue();

        verify(applicationSignatureRepository).save(signatureCaptor.capture());
        ApplicationSignature saved = signatureCaptor.getValue();
        assertThat(saved.getAppId()).isEqualTo(APP_ID);
        assertThat(saved.getSignAlgorithm()).isEqualTo("HMAC-SHA256");
        assertThat(saved.getAppSecret()).isEqualTo(SECRET);
        assertThat(saved.getKeyVersion()).isEqualTo(2);
        assertThat(saved.getVerifySign()).isNull();
        assertThat(saved.getAddSign()).isNull();
        verify(applicationSignatureKeyRepository).save(signatureKeyCaptor.capture());
        ApplicationSignatureKey savedKey = signatureKeyCaptor.getValue();
        assertThat(savedKey.getAppId()).isEqualTo(APP_ID);
        assertThat(savedKey.getKeyVersion()).isEqualTo(2);
        assertThat(savedKey.getStatus()).isEqualTo(SignatureKeyStatus.ACTIVE.name());
    }

    /**
     * 验证未支持算法与过短密钥不能进入运行时配置。
     */
    @Test
    void saveRejectsUnsupportedAlgorithmAndShortSecret() {
        when(applicationRepository.getByAppId(APP_ID)).thenReturn(new Application());

        ApplicationSignatureSaveDTO invalidAlgorithm = validSaveDTO();
        invalidAlgorithm.setSignAlgorithm("RSA");
        assertThatThrownBy(() -> applicationSignatureService.save(invalidAlgorithm))
                .hasMessageContaining("RSA");

        ApplicationSignatureSaveDTO shortSecret = validSaveDTO();
        shortSecret.setAppSecret("short-secret");
        assertThatThrownBy(() -> applicationSignatureService.save(shortSecret))
                .hasMessageContaining("32字节");
    }

    /**
     * 验证管理端回传脱敏密钥时更新保留原密钥。
     */
    @Test
    void updateKeepsStoredSecretWhenMaskedSecretIsSubmitted() {
        when(applicationSignatureRepository.getById(1L)).thenReturn(validEntity());
        when(applicationRepository.getByAppId(APP_ID)).thenReturn(new Application());
        when(applicationSignatureRepository.count(any())).thenReturn(0L);
        when(applicationSignatureRepository.update(any(ApplicationSignature.class), any(Wrapper.class)))
                .thenReturn(true);
        when(applicationSignatureKeyRepository.findVerifiableKey(eq(APP_ID), eq(1), any()))
                .thenReturn(new ApplicationSignatureKey().setId(10L));
        when(applicationSignatureKeyRepository.update(any(ApplicationSignatureKey.class), any(Wrapper.class)))
                .thenReturn(true);

        ApplicationSignatureUpdateDTO updateDTO = new ApplicationSignatureUpdateDTO();
        updateDTO.setId(1L);
        updateDTO.setAppId(APP_ID);
        updateDTO.setSignType("STANDARD_SIGNATURE");
        updateDTO.setSignAlgorithm(" HMAC-SHA256 ");
        updateDTO.setAppKey("signature-key");
        updateDTO.setAppSecret(ApplicationSignatureSecretMasker.MASKED_SECRET);

        assertThat(applicationSignatureService.updateById(updateDTO)).isTrue();

        verify(applicationSignatureRepository).update(signatureCaptor.capture(), any(Wrapper.class));
        ApplicationSignature updated = signatureCaptor.getValue();
        assertThat(updated.getAppSecret()).isEqualTo(SECRET);
        assertThat(updated.getSignAlgorithm()).isEqualTo("HMAC-SHA256");
        assertThat(updated.getKeyVersion()).isEqualTo(1);
    }

    /**
     * 验证管理端查询不会返回真实签名密钥。
     */
    @Test
    void queryMasksApplicationSecret() {
        when(applicationSignatureRepository.getByAppId(APP_ID)).thenReturn(validEntity());

        ApplicationSignatureVO result = applicationSignatureService.getByAppId(APP_ID);

        assertThat(result.getAppSecret()).isEqualTo(ApplicationSignatureSecretMasker.MASKED_SECRET);
    }

    private ApplicationSignatureSaveDTO validSaveDTO() {
        ApplicationSignatureSaveDTO saveDTO = new ApplicationSignatureSaveDTO();
        saveDTO.setAppId(APP_ID);
        saveDTO.setSignType("STANDARD_SIGNATURE");
        saveDTO.setSignAlgorithm(" HMAC-SHA256 ");
        saveDTO.setAppKey("signature-key");
        saveDTO.setAppSecret(" " + SECRET + " ");
        saveDTO.setKeyVersion(2);
        return saveDTO;
    }

    private ApplicationSignature validEntity() {
        ApplicationSignature signature = new ApplicationSignature();
        signature.setId(1L);
        signature.setAppId(APP_ID);
        signature.setSignType("STANDARD_SIGNATURE");
        signature.setSignAlgorithm("HMAC-SHA256");
        signature.setAppKey("signature-key");
        signature.setAppSecret(SECRET);
        signature.setKeyVersion(1);
        return signature;
    }
}
