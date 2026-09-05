package org.apollo.data.gateway.domain.service.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.application.ApplicationSignatureKeyService;
import org.apollo.data.gateway.domain.convert.application.ApplicationSignatureKeyConvert;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureKeyDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureKeySaveDTO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationSignatureKeyVO;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationSignatureKeyRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationSignatureRepository;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignature;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignatureKey;
import org.apollo.data.gateway.infrastructure.framework.signature.SignatureKeyStatus;
import org.apollo.gateway.common.constant.GatewaySignatureConstant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 应用签名密钥管理服务。
 * <p>新版本立即生效，旧版本进入轮换窗口；撤销后的版本立即退出验签链路。</p>
 *
 * @author zhouxinlei
 * @since 2026-09-05
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApplicationSignatureKeyServiceImpl implements ApplicationSignatureKeyService {

    private static final String SYMMETRIC_KEY_TYPE = "SYMMETRIC";

    private final ApplicationSignatureKeyRepository applicationSignatureKeyRepository;
    private final ApplicationSignatureRepository applicationSignatureRepository;
    private final ApplicationRepository applicationRepository;
    private final Clock clock;

    /**
     * 分页查询密钥版本，返回值不暴露真实密钥。
     */
    @Override
    public Page<ApplicationSignatureKeyVO> page(Page<ApplicationSignatureKey> page, ApplicationSignatureKeyDTO queryDTO) {
        Page<ApplicationSignatureKey> keyPage = applicationSignatureKeyRepository.page(page, buildQuery(queryDTO));
        return mask(ApplicationSignatureKeyConvert.INSTANCE.convertApplicationSignatureKeyVoPage(keyPage));
    }

    /**
     * 查询密钥版本列表，返回值不暴露真实密钥。
     */
    @Override
    public List<ApplicationSignatureKeyVO> list(ApplicationSignatureKeyDTO queryDTO) {
        List<ApplicationSignatureKey> keys = applicationSignatureKeyRepository.list(buildQuery(queryDTO));
        return mask(ApplicationSignatureKeyConvert.INSTANCE.convertApplicationSignatureKeyVoList(keys));
    }

    /**
     * 查询密钥详情，返回值不暴露真实密钥。
     */
    @Override
    public ApplicationSignatureKeyVO getById(Long id) {
        return mask(ApplicationSignatureKeyConvert.INSTANCE.convertApplicationSignatureKeyVo(
                applicationSignatureKeyRepository.getById(id)));
    }

    /**
     * 新增密钥版本并原子切换当前版本。
     *
     * @param rotateDTO 轮换命令，expiredAt 表示旧密钥重叠窗口截止时间
     * @return 是否轮换成功
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean rotate(ApplicationSignatureKeySaveDTO rotateDTO) {
        validateRotateRequest(rotateDTO);
        ApplicationSignature signature = applicationSignatureRepository.getByAppIdForUpdate(trim(rotateDTO.getAppId()));
        ArgumentAssert.notNull(signature, "应用签名配置不存在，无法轮换密钥");
        ArgumentAssert.isTrue(signature.getKeyVersion() == null
                        || rotateDTO.getKeyVersion() > signature.getKeyVersion(),
                "新签名密钥版本必须大于当前版本");

        LocalDateTime now = LocalDateTime.now(clock);
        ApplicationSignatureKey activeKey = new ApplicationSignatureKey()
                .setAppId(signature.getAppId())
                .setKeyVersion(rotateDTO.getKeyVersion())
                .setAlgorithm(GatewaySignatureConstant.HMAC_SHA256_ALGORITHM)
                .setSecretKey(trim(rotateDTO.getSecretKey()))
                .setKeyType(SYMMETRIC_KEY_TYPE)
                .setStatus(SignatureKeyStatus.ACTIVE.name())
                .setActivatedAt(now);

        boolean oldKeyPrepared = applicationSignatureKeyRepository.update(
                new ApplicationSignatureKey()
                        .setStatus(SignatureKeyStatus.ROTATING.name())
                        .setExpiredAt(rotateDTO.getExpiredAt()),
                new LambdaUpdateWrapper<ApplicationSignatureKey>()
                        .eq(ApplicationSignatureKey::getAppId, signature.getAppId())
                        .eq(ApplicationSignatureKey::getStatus, SignatureKeyStatus.ACTIVE.name())
                        .ne(ApplicationSignatureKey::getKeyVersion, activeKey.getKeyVersion()));
        boolean newKeySaved = applicationSignatureKeyRepository.save(activeKey);
        ArgumentAssert.isTrue(newKeySaved, "新增签名密钥失败");
        log.debug("应用签名密钥轮换完成，appId={}，旧活跃密钥转过渡={}，新版本={}",
                signature.getAppId(), oldKeyPrepared, activeKey.getKeyVersion());

        boolean signatureUpdated = applicationSignatureRepository.update(
                new ApplicationSignature()
                        .setSignAlgorithm(activeKey.getAlgorithm())
                        .setAppSecret(activeKey.getSecretKey())
                        .setKeyVersion(activeKey.getKeyVersion()),
                new LambdaUpdateWrapper<ApplicationSignature>()
                        .eq(ApplicationSignature::getId, signature.getId()));
        ArgumentAssert.isTrue(signatureUpdated, "更新应用签名当前版本失败");
        applicationRepository.clearApplicationDataCache(signature.getAppId());
        return true;
    }

    /**
     * 撤销密钥版本；撤销结果立即参与运行时判断，不做物理删除。
     *
     * @param id 密钥主键ID
     * @return 是否撤销成功
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean revoke(Long id) {
        ApplicationSignatureKey key = applicationSignatureKeyRepository.getById(id);
        ArgumentAssert.notNull(key, "签名密钥不存在，无法撤销");
        ArgumentAssert.isTrue(!SignatureKeyStatus.REVOKED.name().equals(key.getStatus()), "签名密钥已撤销");

        boolean updated = applicationSignatureKeyRepository.update(
                new ApplicationSignatureKey()
                        .setStatus(SignatureKeyStatus.REVOKED.name())
                        .setExpiredAt(LocalDateTime.now(clock)),
                new LambdaUpdateWrapper<ApplicationSignatureKey>()
                        .eq(ApplicationSignatureKey::getId, key.getId())
                        .eq(ApplicationSignatureKey::getKeyVersion, key.getKeyVersion()));
        ArgumentAssert.isTrue(updated, "撤销签名密钥失败");
        applicationRepository.clearApplicationDataCache(key.getAppId());
        return true;
    }

    /**
     * 校验轮换请求，防止重复版本、弱密钥和无界重叠窗口进入数据库。
     */
    private void validateRotateRequest(ApplicationSignatureKeySaveDTO rotateDTO) {
        ArgumentAssert.notNull(rotateDTO, "签名密钥轮换命令不能为空");
        String appId = trim(rotateDTO.getAppId());
        String secret = trim(rotateDTO.getSecretKey());
        ArgumentAssert.isTrue(appId != null && !appId.isEmpty(), "应用ID不能为空");
        ArgumentAssert.isTrue(rotateDTO.getKeyVersion() != null && rotateDTO.getKeyVersion() > 0,
                "签名密钥版本必须为正整数");
        ArgumentAssert.isTrue(GatewaySignatureConstant.HMAC_SHA256_ALGORITHM.equals(trim(rotateDTO.getAlgorithm())),
                "签名算法【{}】暂不支持", trim(rotateDTO.getAlgorithm()));
        ArgumentAssert.isTrue(secret != null && !ApplicationSignatureSecretMasker.isMasked(secret),
                "签名密钥不能为空或脱敏值");
        ArgumentAssert.isTrue(secret.getBytes(StandardCharsets.UTF_8).length >= 32,
                "签名密钥长度至少32字节");
        ArgumentAssert.isTrue(rotateDTO.getExpiredAt() != null
                        && LocalDateTime.now(clock).isBefore(rotateDTO.getExpiredAt()),
                "旧密钥重叠窗口截止时间必须晚于当前时间");
        long sameVersionCount = applicationSignatureKeyRepository.count(
                new LambdaQueryWrapper<ApplicationSignatureKey>()
                        .eq(ApplicationSignatureKey::getAppId, appId)
                        .eq(ApplicationSignatureKey::getKeyVersion, rotateDTO.getKeyVersion()));
        ArgumentAssert.isTrue(sameVersionCount == 0, "应用【{}】签名密钥版本已存在", appId);
    }

    /**
     * 构建管理端查询条件，并按版本倒序便于查看当前密钥。
     */
    private LambdaQueryWrapper<ApplicationSignatureKey> buildQuery(ApplicationSignatureKeyDTO queryDTO) {
        ApplicationSignatureKeyDTO condition = queryDTO == null ? new ApplicationSignatureKeyDTO() : queryDTO;
        return new LambdaQueryWrapper<ApplicationSignatureKey>()
                .eq(condition.getAppId() != null, ApplicationSignatureKey::getAppId, trim(condition.getAppId()))
                .eq(condition.getKeyVersion() != null, ApplicationSignatureKey::getKeyVersion, condition.getKeyVersion())
                .eq(condition.getAlgorithm() != null, ApplicationSignatureKey::getAlgorithm, trim(condition.getAlgorithm()))
                .eq(condition.getStatus() != null, ApplicationSignatureKey::getStatus, trim(condition.getStatus()))
                .orderByDesc(ApplicationSignatureKey::getKeyVersion);
    }

    /**
     * 管理端返回前统一脱敏。
     */
    private Page<ApplicationSignatureKeyVO> mask(Page<ApplicationSignatureKeyVO> page) {
        page.getRecords().forEach(this::mask);
        return page;
    }

    /**
     * 管理端返回前统一脱敏。
     */
    private List<ApplicationSignatureKeyVO> mask(List<ApplicationSignatureKeyVO> keys) {
        keys.forEach(this::mask);
        return keys;
    }

    /**
     * 管理端返回前统一脱敏。
     */
    private ApplicationSignatureKeyVO mask(ApplicationSignatureKeyVO keyVO) {
        if (keyVO != null) {
            keyVO.setSecretKey(ApplicationSignatureSecretMasker.mask(keyVO.getSecretKey()));
        }
        return keyVO;
    }

    /**
     * 去除首尾空白字符。
     */
    private String trim(String value) {
        return value == null ? null : value.trim();
    }
}
