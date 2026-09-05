package org.apollo.data.gateway.domain.service.application;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureKeySaveDTO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationSignatureKeyVO;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationSignatureKeyRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationSignatureRepository;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignature;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignatureKey;
import org.apollo.data.gateway.infrastructure.framework.signature.SignatureKeyStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link ApplicationSignatureKeyServiceImpl} 单元测试。
 */
@ExtendWith(MockitoExtension.class)
class ApplicationSignatureKeyServiceImplTest {

    private static final String APP_ID = "signature-app";

    private static final String SECRET = "0123456789abcdef0123456789abcdef";

    private static final LocalDateTime NOW = LocalDateTime.ofEpochSecond(0, 0, ZoneOffset.UTC);

    @Mock
    private ApplicationSignatureKeyRepository applicationSignatureKeyRepository;

    @Mock
    private ApplicationSignatureRepository applicationSignatureRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private Clock clock;

    @InjectMocks
    private ApplicationSignatureKeyServiceImpl service;

    @Captor
    private ArgumentCaptor<ApplicationSignatureKey> keyCaptor;

    @Captor
    private ArgumentCaptor<ApplicationSignature> signatureCaptor;

    @BeforeEach
    void setUp() {
        org.mockito.Mockito.lenient().when(clock.instant()).thenReturn(Instant.EPOCH);
        org.mockito.Mockito.lenient().when(clock.getZone()).thenReturn(ZoneOffset.UTC);
    }

    /**
     * 验证轮换会同时完成旧密钥转过渡、新密钥激活和当前版本切换。
     */
    @Test
    @SuppressWarnings("unchecked")
    void rotateMovesOldKeyToRotatingAndActivatesNewKey() {
        ApplicationSignature signature = signature();
        when(applicationSignatureRepository.getByAppIdForUpdate(APP_ID)).thenReturn(signature);
        when(applicationSignatureKeyRepository.count(any())).thenReturn(0L);
        when(applicationSignatureKeyRepository.update(any(ApplicationSignatureKey.class), any(Wrapper.class)))
                .thenReturn(true);
        when(applicationSignatureKeyRepository.save(any(ApplicationSignatureKey.class))).thenReturn(true);
        when(applicationSignatureRepository.update(any(ApplicationSignature.class), any(Wrapper.class)))
                .thenReturn(true);

        assertThat(service.rotate(rotateDTO())).isTrue();

        verify(applicationSignatureKeyRepository).update(keyCaptor.capture(), any(Wrapper.class));
        assertThat(keyCaptor.getValue().getStatus()).isEqualTo(SignatureKeyStatus.ROTATING.name());
        assertThat(keyCaptor.getValue().getExpiredAt()).isEqualTo(NOW.plusMinutes(10));
        verify(applicationSignatureKeyRepository).save(keyCaptor.capture());
        assertThat(keyCaptor.getValue().getKeyVersion()).isEqualTo(2);
        assertThat(keyCaptor.getValue().getStatus()).isEqualTo(SignatureKeyStatus.ACTIVE.name());
        assertThat(keyCaptor.getValue().getSecretKey()).isEqualTo(SECRET);
        verify(applicationSignatureRepository).update(signatureCaptor.capture(), any(Wrapper.class));
        assertThat(signatureCaptor.getValue().getKeyVersion()).isEqualTo(2);
        verify(applicationRepository).clearApplicationDataCache(APP_ID);
    }

    /**
     * 验证新版本必须大于当前版本且重叠窗口必须在未来。
     */
    @Test
    void rotateRejectsLowerVersionAndExpiredOverlapWindow() {
        when(applicationSignatureRepository.getByAppIdForUpdate(APP_ID)).thenReturn(signature());
        ApplicationSignatureKeySaveDTO lowerVersion = rotateDTO();
        lowerVersion.setKeyVersion(1);
        assertThatThrownBy(() -> service.rotate(lowerVersion))
                .hasMessageContaining("大于当前版本");

        ApplicationSignatureKeySaveDTO expiredWindow = rotateDTO();
        expiredWindow.setExpiredAt(NOW.minusMinutes(1));
        assertThatThrownBy(() -> service.rotate(expiredWindow))
                .hasMessageContaining("晚于当前时间");
    }

    /**
     * 验证撤销只做状态标记并立即失效，不物理删除密钥。
     */
    @Test
    @SuppressWarnings("unchecked")
    void revokeMarksKeyRevokedWithoutDelete() {
        ApplicationSignatureKey key = new ApplicationSignatureKey()
                .setId(10L)
                .setAppId(APP_ID)
                .setKeyVersion(1)
                .setStatus(SignatureKeyStatus.ACTIVE.name());
        when(applicationSignatureKeyRepository.getById(10L)).thenReturn(key);
        when(applicationSignatureKeyRepository.update(any(ApplicationSignatureKey.class), any(Wrapper.class)))
                .thenReturn(true);

        assertThat(service.revoke(10L)).isTrue();

        verify(applicationSignatureKeyRepository).update(keyCaptor.capture(), any(Wrapper.class));
        assertThat(keyCaptor.getValue().getStatus()).isEqualTo(SignatureKeyStatus.REVOKED.name());
        assertThat(keyCaptor.getValue().getExpiredAt()).isEqualTo(NOW);
        verify(applicationRepository).clearApplicationDataCache(APP_ID);
    }

    /**
     * 验证管理端列表不会返回真实密钥。
     */
    @Test
    void listMasksSecretKey() {
        ApplicationSignatureKey key = new ApplicationSignatureKey()
                .setAppId(APP_ID)
                .setKeyVersion(1)
                .setSecretKey(SECRET);
        when(applicationSignatureKeyRepository.list(any(Wrapper.class))).thenReturn(List.of(key));

        List<ApplicationSignatureKeyVO> result = service.list(new org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureKeyDTO());

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getSecretKey()).isEqualTo(ApplicationSignatureSecretMasker.MASKED_SECRET);
    }

    private ApplicationSignatureKeySaveDTO rotateDTO() {
        return new ApplicationSignatureKeySaveDTO()
                .setAppId(APP_ID)
                .setKeyVersion(2)
                .setAlgorithm("HMAC-SHA256")
                .setSecretKey(SECRET)
                .setExpiredAt(NOW.plusMinutes(10));
    }

    private ApplicationSignature signature() {
        return new ApplicationSignature()
                .setId(1L)
                .setAppId(APP_ID)
                .setSignAlgorithm("HMAC-SHA256")
                .setKeyVersion(1);
    }
}
