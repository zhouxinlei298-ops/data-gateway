package org.apollo.data.gateway.domain.service.system;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.apollo.data.gateway.domain.model.dto.system.TenantSignatureSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantSignatureUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.TenantSignatureVO;
import org.apollo.data.gateway.domain.repository.system.TenantInfoRepository;
import org.apollo.data.gateway.domain.repository.system.TenantSignatureRepository;
import org.apollo.data.gateway.infrastructure.entity.system.TenantInfo;
import org.apollo.data.gateway.infrastructure.entity.system.TenantSignature;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 租户签名管理服务测试。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
@ExtendWith(MockitoExtension.class)
class TenantSignatureServiceImplTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef";

    @Mock
    private TenantSignatureRepository tenantSignatureRepository;

    @Mock
    private TenantInfoRepository tenantInfoRepository;

    @InjectMocks
    private TenantSignatureServiceImpl tenantSignatureService;

    @Test
    void saveNormalizesAndPersistsValidTenantSignature() {
        when(tenantInfoRepository.getByTenantId("tenant-a")).thenReturn(new TenantInfo());
        when(tenantSignatureRepository.getByTenantId("tenant-a")).thenReturn(null);
        when(tenantSignatureRepository.countRawByAccessKeyId("ak-tenant-a", null)).thenReturn(0);
        when(tenantSignatureRepository.save(any(TenantSignature.class))).thenReturn(true);

        assertThat(tenantSignatureService.save(validSaveDTO())).isTrue();

        ArgumentCaptor<TenantSignature> captor = ArgumentCaptor.forClass(TenantSignature.class);
        verify(tenantSignatureRepository).save(captor.capture());
        TenantSignature saved = captor.getValue();
        assertThat(saved.getTenantId()).isEqualTo("tenant-a");
        assertThat(saved.getAccessKeySecret()).isEqualTo(SECRET);
        assertThat(saved.getSignAlgorithm()).isEqualTo("SPARK1-HMAC-SHA256");
        assertThat(saved.getStatus()).isTrue();
    }

    @Test
    void saveRejectsShortSecretAndDuplicateTenant() {
        when(tenantInfoRepository.getByTenantId("tenant-a")).thenReturn(new TenantInfo());
        TenantSignatureSaveDTO shortSecret = validSaveDTO();
        shortSecret.setAccessKeySecret("short-secret");
        assertThatThrownBy(() -> tenantSignatureService.save(shortSecret)).hasMessageContaining("32字节");

        when(tenantSignatureRepository.getByTenantId("tenant-a")).thenReturn(new TenantSignature());
        assertThatThrownBy(() -> tenantSignatureService.save(validSaveDTO())).hasMessageContaining("已存在签名");
    }

    @Test
    void saveRestoresDeletedRowBeforeNormalUpdate() {
        TenantSignature deleted = validEntity().setIsDelete(true);
        when(tenantInfoRepository.getByTenantId("tenant-a")).thenReturn(new TenantInfo());
        when(tenantSignatureRepository.getByTenantId("tenant-a")).thenReturn(deleted);
        when(tenantSignatureRepository.countRawByAccessKeyId("ak-tenant-a", 1L)).thenReturn(0);
        when(tenantSignatureRepository.restoreById(1L)).thenReturn(true);
        when(tenantSignatureRepository.updateById(any(TenantSignature.class))).thenReturn(true);

        assertThat(tenantSignatureService.save(validSaveDTO())).isTrue();

        verify(tenantSignatureRepository).restoreById(1L);
        verify(tenantSignatureRepository).updateById(any(TenantSignature.class));
    }

    @Test
    void updateKeepsSecretWhenBlankOrMaskedAndReturnsMaskedQuery() {
        when(tenantSignatureRepository.getRawById(1L)).thenReturn(validEntity());
        when(tenantInfoRepository.getByTenantId("tenant-a")).thenReturn(new TenantInfo());
        when(tenantSignatureRepository.countRawByTenantId("tenant-a", 1L)).thenReturn(0);
        when(tenantSignatureRepository.countRawByAccessKeyId("ak-tenant-a", 1L)).thenReturn(0);
        when(tenantSignatureRepository.updateById(any(TenantSignature.class))).thenReturn(true);

        TenantSignatureUpdateDTO blankSecret = validUpdateDTO();
        blankSecret.setAccessKeySecret(" ");
        assertThat(tenantSignatureService.updateById(blankSecret)).isTrue();

        TenantSignatureUpdateDTO maskedSecret = validUpdateDTO();
        maskedSecret.setAccessKeySecret(TenantSignatureSecretMasker.MASKED_SECRET);
        assertThat(tenantSignatureService.updateById(maskedSecret)).isTrue();

        ArgumentCaptor<TenantSignature> captor = ArgumentCaptor.forClass(TenantSignature.class);
        verify(tenantSignatureRepository, times(2)).updateById(captor.capture());
        assertThat(captor.getAllValues()).allSatisfy(item -> assertThat(item.getAccessKeySecret()).isEqualTo(SECRET));

        when(tenantSignatureRepository.getById(1L)).thenReturn(validEntity());
        TenantSignatureVO vo = tenantSignatureService.getById(1L);
        assertThat(vo.getAccessKeySecretMasked()).isEqualTo(TenantSignatureSecretMasker.MASKED_SECRET);
        assertThat(vo.getAccessKeyConfigured()).isTrue();
    }

    private TenantSignatureSaveDTO validSaveDTO() {
        return new TenantSignatureSaveDTO()
                .setTenantId("tenant-a")
                .setAccessKeyId("ak-tenant-a")
                .setAccessKeySecret(SECRET)
                .setSignAlgorithm(" SPARK1-HMAC-SHA256 ")
                .setKeyVersion(1)
                .setStatus(true);
    }

    private TenantSignatureUpdateDTO validUpdateDTO() {
        return new TenantSignatureUpdateDTO()
                .setId(1L)
                .setTenantId("tenant-a")
                .setAccessKeyId("ak-tenant-a")
                .setSignAlgorithm("SPARK1-HMAC-SHA256")
                .setKeyVersion(1)
                .setStatus(true);
    }

    private TenantSignature validEntity() {
        return new TenantSignature()
                .setId(1L)
                .setTenantId("tenant-a")
                .setAccessKeyId("ak-tenant-a")
                .setAccessKeySecret(SECRET)
                .setSignAlgorithm("SPARK1-HMAC-SHA256")
                .setKeyVersion(1)
                .setStatus(true);
    }
}
