package org.apollo.data.gateway.domain.service.system;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import java.nio.charset.StandardCharsets;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.apollo.data.gateway.application.service.system.TenantSignatureService;
import org.apollo.data.gateway.domain.convert.system.TenantSignatureConvert;
import org.apollo.data.gateway.domain.model.dto.system.TenantSignatureDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantSignatureSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantSignatureUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.TenantSignatureVO;
import org.apollo.data.gateway.domain.repository.system.TenantInfoRepository;
import org.apollo.data.gateway.domain.repository.system.TenantSignatureRepository;
import org.apollo.data.gateway.infrastructure.entity.system.TenantSignature;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 租户签名管理服务实现。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
@Service
@RequiredArgsConstructor
public class TenantSignatureServiceImpl implements TenantSignatureService {

    private static final String SUPPORTED_SIGN_ALGORITHM = "SPARK1-HMAC-SHA256";

    private final TenantSignatureRepository tenantSignatureRepository;
    private final TenantInfoRepository tenantInfoRepository;

    @Override
    public Page<TenantSignatureVO> page(Page<TenantSignature> page, TenantSignatureDTO dto) {
        Page<TenantSignature> sourcePage = tenantSignatureRepository.page(page, buildWrapper(normalizeQuery(dto)));
        Page<TenantSignatureVO> resultPage = new Page<>(sourcePage.getCurrent(), sourcePage.getSize(),
                sourcePage.getTotal());
        resultPage.setRecords(sourcePage.getRecords().stream().map(this::toSecretSafeVo).toList());
        return resultPage;
    }

    @Override
    public List<TenantSignatureVO> list(TenantSignatureDTO dto) {
        return tenantSignatureRepository.list(buildWrapper(normalizeQuery(dto)))
                .stream().map(this::toSecretSafeVo).toList();
    }

    @Override
    public TenantSignatureVO getById(Long id) {
        TenantSignature signature = tenantSignatureRepository.getById(id);
        ArgumentAssert.notNull(signature, "租户签名不存在");
        return toSecretSafeVo(signature);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300,
            rollbackFor = Exception.class)
    public boolean save(TenantSignatureSaveDTO dto) {
        TenantSignature signature = TenantSignatureConvert.INSTANCE.convertTenantSignature(dto);
        normalize(signature);
        if (signature.getStatus() == null) {
            signature.setStatus(true);
        }
        validateTenant(signature.getTenantId());
        validateConfiguration(signature);
        TenantSignature existing = tenantSignatureRepository.getByTenantId(signature.getTenantId());
        Long excludeId = existing == null ? null : existing.getId();
        ArgumentAssert.isTrue(tenantSignatureRepository
                .countRawByAccessKeyId(signature.getAccessKeyId(), excludeId) == 0, "访问密钥已被占用");
        if (existing != null) {
            ArgumentAssert.isTrue(Boolean.TRUE.equals(existing.getIsDelete()), "租户【{}】已存在签名",
                    signature.getTenantId());
            ArgumentAssert.isTrue(tenantSignatureRepository.restoreById(existing.getId()), "租户签名恢复失败");
            ArgumentAssert.isTrue(tenantSignatureRepository.updateById(signature), "租户签名恢复更新失败");
            return true;
        }
        return tenantSignatureRepository.save(signature);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300,
            rollbackFor = Exception.class)
    public boolean updateById(TenantSignatureUpdateDTO dto) {
        TenantSignature existing = tenantSignatureRepository.getRawById(dto.getId());
        ArgumentAssert.notNull(existing, "租户签名不存在");
        ArgumentAssert.isTrue(!Boolean.TRUE.equals(existing.getIsDelete()), "租户签名已删除");
        dto.setAccessKeySecret(keepExistingSecret(dto.getAccessKeySecret(), existing.getAccessKeySecret()));
        TenantSignature signature = TenantSignatureConvert.INSTANCE.convertTenantSignature(dto);
        normalize(signature);
        validateTenant(signature.getTenantId());
        validateConfiguration(signature);
        ArgumentAssert.isTrue(tenantSignatureRepository
                .countRawByTenantId(signature.getTenantId(), signature.getId()) == 0, "租户【{}】已存在签名",
                signature.getTenantId());
        ArgumentAssert.isTrue(tenantSignatureRepository
                .countRawByAccessKeyId(signature.getAccessKeyId(), signature.getId()) == 0, "访问密钥已被占用");
        return tenantSignatureRepository.updateById(signature);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300,
            rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        TenantSignature signature = tenantSignatureRepository.getById(id);
        ArgumentAssert.notNull(signature, "租户签名不存在");
        return tenantSignatureRepository.removeById(id);
    }

    private LambdaQueryWrapper<TenantSignature> buildWrapper(TenantSignature query) {
        return new LambdaQueryWrapper<TenantSignature>()
                .eq(query.getId() != null, TenantSignature::getId, query.getId())
                .eq(query.getTenantId() != null, TenantSignature::getTenantId, query.getTenantId())
                .eq(query.getAccessKeyId() != null, TenantSignature::getAccessKeyId, query.getAccessKeyId())
                .eq(query.getSignAlgorithm() != null, TenantSignature::getSignAlgorithm, query.getSignAlgorithm())
                .eq(query.getKeyVersion() != null, TenantSignature::getKeyVersion, query.getKeyVersion())
                .eq(query.getStatus() != null, TenantSignature::getStatus, query.getStatus())
                .orderByDesc(TenantSignature::getCreatedAt)
                .orderByDesc(TenantSignature::getId);
    }

    private void validateTenant(String tenantId) {
        ArgumentAssert.notNull(tenantInfoRepository.getByTenantId(tenantId), "租户不存在");
    }

    private void validateConfiguration(TenantSignature signature) {
        ArgumentAssert.isTrue(SUPPORTED_SIGN_ALGORITHM.equals(signature.getSignAlgorithm()),
                "签名算法【{}】暂不支持", signature.getSignAlgorithm());
        ArgumentAssert.isTrue(signature.getAccessKeySecret() != null
                && signature.getAccessKeySecret().getBytes(StandardCharsets.UTF_8).length >= 32,
                "签名密钥长度至少32字节");
        ArgumentAssert.isTrue(signature.getKeyVersion() != null && signature.getKeyVersion() > 0,
                "签名密钥版本必须为正整数");
    }

    private String keepExistingSecret(String submittedSecret, String storedSecret) {
        return submittedSecret == null || submittedSecret.trim().isEmpty()
                || TenantSignatureSecretMasker.isMasked(submittedSecret) ? storedSecret : submittedSecret.trim();
    }

    private TenantSignature normalize(TenantSignature signature) {
        signature.setTenantId(trim(signature.getTenantId()));
        signature.setAccessKeyId(trim(signature.getAccessKeyId()));
        signature.setAccessKeySecret(trim(signature.getAccessKeySecret()));
        signature.setSignAlgorithm(trim(signature.getSignAlgorithm()));
        return signature;
    }

    private TenantSignature normalizeQuery(TenantSignatureDTO dto) {
        return normalize(TenantSignatureConvert.INSTANCE.convertTenantSignature(dto));
    }

    private TenantSignatureVO toSecretSafeVo(TenantSignature signature) {
        TenantSignatureVO vo = TenantSignatureConvert.INSTANCE.convertTenantSignatureVo(signature);
        vo.setAccessKeySecretMasked(TenantSignatureSecretMasker.MASKED_SECRET);
        vo.setAccessKeyConfigured(signature.getAccessKeySecret() != null);
        return vo;
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }
}
