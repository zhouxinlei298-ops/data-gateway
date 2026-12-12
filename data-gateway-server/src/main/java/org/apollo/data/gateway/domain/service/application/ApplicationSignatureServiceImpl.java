package org.apollo.data.gateway.domain.service.application;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.signature.core.CredentialVersionState;
import com.github.sparkzxl.signature.core.IssuedSignatureCredential;
import com.github.sparkzxl.signature.core.LocalCsprngCredentialIssuer;
import com.github.sparkzxl.signature.core.RotatedSignatureCredential;
import com.github.sparkzxl.signature.core.SignatureCredentialIssueRequest;
import com.github.sparkzxl.signature.core.SignatureCredentialIssuer;
import com.github.sparkzxl.signature.core.SignatureSecretMaterial;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.application.ApplicationSignatureService;
import org.apollo.data.gateway.application.service.application.IssuedApplicationSignature;
import org.apollo.data.gateway.domain.convert.application.ApplicationSignatureConvert;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationSignatureVO;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationSignatureRepository;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignature;
import org.apollo.data.gateway.infrastructure.framework.signature.SignatureSecretProtector;
import org.apollo.gateway.common.constant.GatewaySignatureConstant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * <p>
 * 应用签名配置 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 * @see ApplicationSignatureService
 */
@Slf4j
@Service
public class ApplicationSignatureServiceImpl implements ApplicationSignatureService {

    /**
     * V3 仅开放 Spark Signature v1，管理端保存时提前拒绝未支持算法。
     */
    private static final String SUPPORTED_SIGN_ALGORITHM = GatewaySignatureConstant.SPARK1_HMAC_SHA256_ALGORITHM;

    private final ApplicationSignatureRepository applicationSignatureRepository;

    private final ApplicationRepository applicationRepository;

    private final SignatureCredentialIssuer issuer;

    private final SignatureSecretProtector secretCipher;

    private final org.apollo.data.gateway.infrastructure.framework.cache.CredentialCacheEvictService credentialCacheEvictService;

    /**
     * 创建应用签名配置服务。
     *
     * @param applicationSignatureRepository 签名凭据仓储
     * @param applicationRepository 应用与缓存仓储
     * @param issuer 协议库凭据签发器
     * @param secretCipher secret 加密器
     * @param credentialCacheEvictService 凭据本地缓存失效发布（T3,骨架态开关默认关闭,发布服务自身 no-op）
     */
    public ApplicationSignatureServiceImpl(
            ApplicationSignatureRepository applicationSignatureRepository,
            ApplicationRepository applicationRepository,
            SignatureCredentialIssuer issuer,
            SignatureSecretProtector secretCipher,
            org.apollo.data.gateway.infrastructure.framework.cache.CredentialCacheEvictService credentialCacheEvictService) {
        this.applicationSignatureRepository = applicationSignatureRepository;
        this.applicationRepository = applicationRepository;
        this.issuer = issuer;
        this.secretCipher = secretCipher;
        this.credentialCacheEvictService = credentialCacheEvictService;
    }

    /**
     * 分页条件查询
     *
     * @param applicationSignatureDto 应用签名配置DTO对象
     * @param page 分页入参
     * @return 匹配条件的分页查询结果
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<ApplicationSignatureVO> page(Page<ApplicationSignature> page,
            ApplicationSignatureDTO applicationSignatureDto) {
        queryPageCheck(applicationSignatureDto);
        ApplicationSignature applicationSignature = convertPageQueryApplicationSignature(applicationSignatureDto);
        QueryWrapper<ApplicationSignature> queryWrapper = new QueryWrapper<>(applicationSignature);
        buildPageQueryWrapper(applicationSignature, queryWrapper);
        Page<ApplicationSignature> applicationSignaturePage = applicationSignatureRepository.page(page, queryWrapper);
        return assignment(convertApplicationSignatureVoPage(applicationSignaturePage));
    }

    /**
     * 分页条件检查
     *
     * @param applicationSignatureDto 应用签名配置DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(ApplicationSignatureDTO applicationSignatureDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param applicationSignatureDto 应用签名配置DTO对象
     * @return 转换后的ApplicationSignature 对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApplicationSignature convertPageQueryApplicationSignature(ApplicationSignatureDTO applicationSignatureDto) {
        return ApplicationSignatureConvert.INSTANCE.convertApplicationSignature(applicationSignatureDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param applicationSignature 应用签名配置
     * @param queryWrapper 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(ApplicationSignature applicationSignature,
            QueryWrapper<ApplicationSignature> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param applicationSignatureVOPage 分页显示VO
     * @return 完成字段补充后的分页记录
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApplicationSignatureVO> assignment(Page<ApplicationSignatureVO> applicationSignatureVOPage) {
        applicationSignatureVOPage.getRecords().forEach(this::maskSecret);
        return applicationSignatureVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page 分页显示VO
     * @return 转换后的Page<ApplicationSignatureVO> 对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApplicationSignatureVO> convertApplicationSignatureVoPage(Page<ApplicationSignature> page) {
        return ApplicationSignatureConvert.INSTANCE.convertApplicationSignatureVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param applicationSignatureDto 应用签名配置DTO对象
     * @return 匹配条件的记录列表
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public List<ApplicationSignatureVO> list(ApplicationSignatureDTO applicationSignatureDto) {
        queryListCheck(applicationSignatureDto);
        ApplicationSignature applicationSignature = convertApplicationSignatureListQuery(applicationSignatureDto);
        QueryWrapper<ApplicationSignature> queryWrapper = new QueryWrapper<>(applicationSignature);
        buildListQueryWrapper(applicationSignature, queryWrapper);
        List<ApplicationSignature> applicationSignatureList = applicationSignatureRepository.list(queryWrapper);
        List<ApplicationSignatureVO> applicationSignatureVoList = convertApplicationSignatureVoList(
                applicationSignatureList);
        return assignment(applicationSignatureVoList);
    }

    /**
     * 集合条件检查
     *
     * @param applicationSignatureDto 应用签名配置DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(ApplicationSignatureDTO applicationSignatureDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param applicationSignatureDto 应用签名配置DTO对象
     * @return 转换后的ApplicationSignature 对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApplicationSignature convertApplicationSignatureListQuery(ApplicationSignatureDTO applicationSignatureDto) {
        return ApplicationSignatureConvert.INSTANCE.convertApplicationSignature(applicationSignatureDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param applicationSignature 应用签名配置
     * @param queryWrapper 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(ApplicationSignature applicationSignature,
            QueryWrapper<ApplicationSignature> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param applicationSignatureList 应用签名配置列表
     * @return 转换后的List<ApplicationSignatureVO> 对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<ApplicationSignatureVO> convertApplicationSignatureVoList(
            List<ApplicationSignature> applicationSignatureList) {
        return ApplicationSignatureConvert.INSTANCE.convertApplicationSignatureVoList(applicationSignatureList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param applicationSignatureVoList 应用签名配置VO列表
     * @return 匹配条件的记录列表
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private List<ApplicationSignatureVO> assignment(List<ApplicationSignatureVO> applicationSignatureVoList) {
        applicationSignatureVoList.forEach(this::maskSecret);
        return applicationSignatureVoList;
    }

    /**
     * 单条条件查询
     *
     * @param id 记录标识
     * @return 应用签名配置详情，密钥已脱敏
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public ApplicationSignatureVO getById(Long id) {
        ApplicationSignature applicationSignature = applicationSignatureRepository.getById(id);
        ApplicationSignatureVO applicationSignatureVo = convertApplicationSignatureVo(applicationSignature);
        return assignment(applicationSignatureVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param applicationSignature 应用签名配置
     * @return 转换后的ApplicationSignatureVO 对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApplicationSignatureVO convertApplicationSignatureVo(ApplicationSignature applicationSignature) {
        return ApplicationSignatureConvert.INSTANCE.convertApplicationSignatureVo(applicationSignature);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param applicationSignatureVO 应用签名配置VO
     * @return 应用签名配置详情，密钥已脱敏
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApplicationSignatureVO assignment(ApplicationSignatureVO applicationSignatureVO) {
        maskSecret(applicationSignatureVO);
        return applicationSignatureVO;
    }

    /**
     * 新增应用签名配置
     *
     * @param applicationSignatureSaveDto 应用签名配置新增对象
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300,
            rollbackFor = Exception.class)
    public boolean save(ApplicationSignatureSaveDTO applicationSignatureSaveDto) {
        saveCheck(applicationSignatureSaveDto);
        ApplicationSignature applicationSignature = convertApplicationSignatureSaveModel(applicationSignatureSaveDto);
        normalize(applicationSignature);
        applicationRepository.clearApplicationDataCache(applicationSignature.getAppId());
        credentialCacheEvictService.evictByAppId(applicationSignature.getAppId());
        boolean saved = applicationSignatureRepository.save(applicationSignature);
        ArgumentAssert.isTrue(saved, "应用签名配置保存失败");
        return true;
    }

    /**
     * 保存检查
     *
     * @param applicationSignatureSaveDto 应用签名配置保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(ApplicationSignatureSaveDTO applicationSignatureSaveDto) {
        if (applicationSignatureSaveDto.getKeyVersion() == null) {
            applicationSignatureSaveDto.setKeyVersion(1);
        }
        validateSignatureConfiguration(applicationSignatureSaveDto.getAppId(),
                applicationSignatureSaveDto.getSignAlgorithm(), applicationSignatureSaveDto.getAppSecret(),
                applicationSignatureSaveDto.getKeyVersion(), null);
    }

    /**
     * 新增模型转换
     *
     * @param applicationSignatureSaveDto 应用签名配置保存Dto
     * @return 转换后的ApplicationSignature 对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApplicationSignature convertApplicationSignatureSaveModel(
            ApplicationSignatureSaveDTO applicationSignatureSaveDto) {
        return ApplicationSignatureConvert.INSTANCE.convertApplicationSignature(applicationSignatureSaveDto);
    }

    /**
     * 修改应用签名配置
     *
     * @param applicationSignatureUpdateDto 应用签名配置修改Dto
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300,
            rollbackFor = Exception.class)
    public boolean updateById(ApplicationSignatureUpdateDTO applicationSignatureUpdateDto) {
        updateCheck(applicationSignatureUpdateDto);
        ApplicationSignature applicationSignature = convertUpdateApplicationSignatureModel(
                applicationSignatureUpdateDto);
        normalize(applicationSignature);
        LambdaUpdateWrapper<ApplicationSignature> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(applicationSignature, lambdaUpdateWrapper);
        applicationRepository.clearApplicationDataCache(applicationSignature.getAppId());
        credentialCacheEvictService.evictByAppId(applicationSignature.getAppId());
        boolean updated = applicationSignatureRepository.update(applicationSignature, lambdaUpdateWrapper);
        ArgumentAssert.isTrue(updated, "应用签名配置更新失败");
        return true;
    }

    /**
     * 更新检查
     *
     * @param applicationSignatureUpdateDto 应用签名配置更新对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(ApplicationSignatureUpdateDTO applicationSignatureUpdateDto) {
        ApplicationSignature existingSignature = applicationSignatureRepository
            .getById(applicationSignatureUpdateDto.getId());
        ArgumentAssert.notNull(existingSignature, "应用签名配置不存在，无法更新");
        if (applicationSignatureUpdateDto.getKeyVersion() == null) {
            applicationSignatureUpdateDto
                .setKeyVersion(existingSignature.getKeyVersion() == null ? 1 : existingSignature.getKeyVersion());
        }
        String effectiveSecret = ApplicationSignatureSecretMasker.isMasked(applicationSignatureUpdateDto.getAppSecret())
                ? existingSignature.getAppSecret() : applicationSignatureUpdateDto.getAppSecret();
        applicationSignatureUpdateDto.setAppSecret(effectiveSecret);
        validateSignatureConfiguration(applicationSignatureUpdateDto.getAppId(),
                applicationSignatureUpdateDto.getSignAlgorithm(), effectiveSecret,
                applicationSignatureUpdateDto.getKeyVersion(), applicationSignatureUpdateDto.getId());
    }

    /**
     * 构建修改条件
     *
     * @param applicationSignature 应用签名配置
     * @param updateWrapper 更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(ApplicationSignature applicationSignature,
            LambdaUpdateWrapper<ApplicationSignature> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(ApplicationSignature::getId, applicationSignature.getId());
    }

    /**
     * 修改模型转换
     *
     * @param applicationSignatureUpdateDto 应用签名配置更新对象
     * @return 转换后的ApplicationSignature 对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public ApplicationSignature convertUpdateApplicationSignatureModel(
            ApplicationSignatureUpdateDTO applicationSignatureUpdateDto) {
        ArgumentAssert.notNull(applicationSignatureUpdateDto.getId(), "id不能为空");
        return ApplicationSignatureConvert.INSTANCE.convertApplicationSignature(applicationSignatureUpdateDto);
    }

    /**
     * 删除
     *
     * @param id 记录标识
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300,
            rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        ApplicationSignature applicationSignature = applicationSignatureRepository.getById(id);
        ArgumentAssert.notNull(applicationSignature, "应用签名配置为空，无法删除");
        applicationRepository.clearApplicationDataCache(applicationSignature.getAppId());
        credentialCacheEvictService.evictByAppId(applicationSignature.getAppId());
        return applicationSignatureRepository.removeById(id);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ApplicationSignatureVO getByAppId(String appId) {
        ApplicationSignature applicationSignature = applicationSignatureRepository.getByAppId(appId);
        ApplicationSignatureVO applicationSignatureVo = convertApplicationSignatureVo(applicationSignature);
        return assignment(applicationSignatureVo);
    }

    /**
     * 管理面签发新凭据；secret 加密落库并一次性返回。
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300,
            rollbackFor = Exception.class)
    public IssuedApplicationSignature issue(String appId, Instant validFrom, Instant validUntil) {
        String normalizedAppId = trim(appId);
        ArgumentAssert.notNull(applicationRepository.getByAppId(normalizedAppId), "应用数据不存在");
        SignatureCredentialIssueRequest request =
                new SignatureCredentialIssueRequest(normalizedAppId, validFrom, validUntil);
        IssuedSignatureCredential issued = issuer.issue(request);
        try {
            byte[] secret = issued.getSecret().getBytes();
            try {
                ApplicationSignature signature = new ApplicationSignature()
                    .setAppId(normalizedAppId)
                    .setSignType("STANDARD_SIGNATURE")
                    .setSignAlgorithm(SUPPORTED_SIGN_ALGORITHM)
                    .setAppKey(issued.getAccessKeyId())
                    .setAppSecret(secretCipher.encrypt(secret))
                    .setAlgorithmName("HmacSHA256")
                    .setKeyVersion(Integer.valueOf(issued.getKeyVersion()))
                    .setCredentialState(CredentialVersionState.ACTIVE.name())
                    .setEnabled(true)
                    .setValidFrom(LocalDateTime.ofInstant(validFrom, ZoneOffset.UTC))
                    .setValidUntil(LocalDateTime.ofInstant(validUntil, ZoneOffset.UTC));
                normalize(signature);
                ArgumentAssert.isTrue(applicationSignatureRepository.save(signature), "签名凭据写入失败");
                applicationRepository.clearApplicationDataCache(normalizedAppId);
                credentialCacheEvictService.evictByAppId(normalizedAppId);
                return new IssuedApplicationSignature(
                        issued.getAccessKeyId(), Integer.valueOf(issued.getKeyVersion()),
                        new SignatureSecretMaterial(secret));
            } finally {
                Arrays.fill(secret, (byte) 0);
            }
        } finally {
            issued.close();
        }
    }

    /**
     * 管理面同 AK 轮换；同一事务内原子完成旧 RETIRING 和新 ACTIVE。
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300,
            rollbackFor = Exception.class)
    public IssuedApplicationSignature rotate(
            String accessKeyId, Instant newValidFrom, Instant newValidUntil) {
        String normalizedKey = trim(accessKeyId);
        ArgumentAssert.notNull(normalizedKey, "访问密钥不能为空");
        ApplicationSignature oldSignature =
                applicationSignatureRepository.getActiveByAppKey(normalizedKey);
        ArgumentAssert.notNull(oldSignature, "访问密钥不存在或没有 ACTIVE 凭据");
        SignatureCredentialIssueRequest request = new SignatureCredentialIssueRequest(
                oldSignature.getAppId(), newValidFrom, newValidUntil);
        RotatedSignatureCredential rotated = issuer.rotate(normalizedKey, request);
        try {
            byte[] secret = rotated.getSecret().getBytes();
            try {
                oldSignature.setCredentialState(CredentialVersionState.RETIRING.name());
                ArgumentAssert.isTrue(applicationSignatureRepository.updateById(oldSignature),
                        "旧签名凭据更新失败");
                ApplicationSignature signature = new ApplicationSignature()
                    .setAppId(oldSignature.getAppId())
                    .setSignType(oldSignature.getSignType())
                    .setSignAlgorithm(oldSignature.getSignAlgorithm())
                    .setAppKey(normalizedKey)
                    .setAppSecret(secretCipher.encrypt(secret))
                    .setAlgorithmName(oldSignature.getAlgorithmName())
                    .setKeyVersion(Integer.valueOf(rotated.getNewKeyVersion()))
                    .setCredentialState(CredentialVersionState.ACTIVE.name())
                    .setEnabled(true)
                    .setValidFrom(LocalDateTime.ofInstant(newValidFrom, ZoneOffset.UTC))
                    .setValidUntil(LocalDateTime.ofInstant(newValidUntil, ZoneOffset.UTC));
                normalize(signature);
                ArgumentAssert.isTrue(applicationSignatureRepository.save(signature), "新签名凭据写入失败");
                applicationRepository.clearApplicationDataCache(oldSignature.getAppId());
                // appId 维度逐出同时覆盖旧版本（RETIRING 重叠窗口语义不变）与新版本条目
                credentialCacheEvictService.evictByAppId(oldSignature.getAppId());
                return new IssuedApplicationSignature(
                        normalizedKey, Integer.valueOf(rotated.getNewKeyVersion()),
                        new SignatureSecretMaterial(secret));
            } finally {
                Arrays.fill(secret, (byte) 0);
            }
        } finally {
            rotated.close();
        }
    }

    /**
     * 管理面按版本精确吊销。
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300,
            rollbackFor = Exception.class)
    public void revoke(String accessKeyId, Integer keyVersion, String reason) {
        String normalizedKey = trim(accessKeyId);
        ArgumentAssert.notNull(normalizedKey, "访问密钥不能为空");
        ArgumentAssert.isTrue(keyVersion != null && keyVersion > 0, "签名密钥版本必须为正整数");
        issuer.revoke(normalizedKey, String.valueOf(keyVersion), reason);
        ApplicationSignature signature = applicationSignatureRepository
            .getByAppKeyAndKeyVersion(normalizedKey, keyVersion);
        ArgumentAssert.notNull(signature, "签名凭据不存在");
        signature.setCredentialState(CredentialVersionState.REVOKED.name());
        signature.setEnabled(false);
        signature.setAppSecret(null);
        ArgumentAssert.isTrue(applicationSignatureRepository.updateById(signature), "签名凭据吊销失败");
        applicationRepository.clearApplicationDataCache(signature.getAppId());
        credentialCacheEvictService.evictByKey(normalizedKey, String.valueOf(keyVersion));
    }

    /**
     * 清理重叠窗口到期的 RETIRING 版本。
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300,
            rollbackFor = Exception.class)
    public int retireExpired(java.time.Duration overlap) {
        if (!(issuer instanceof LocalCsprngCredentialIssuer localIssuer)) {
            throw new IllegalStateException("credential issuer does not support retireExpired");
        }
        int count = 0;
        for (String expiredKey : localIssuer.retireExpired(overlap)) {
            int separator = expiredKey.lastIndexOf(':');
            if (separator <= 0 || separator == expiredKey.length() - 1) {
                continue;
            }
            ApplicationSignature signature = applicationSignatureRepository
                .getByAppKeyAndKeyVersion(
                        expiredKey.substring(0, separator),
                        Integer.valueOf(expiredKey.substring(separator + 1)));
            if (signature == null) {
                continue;
            }
            signature.setCredentialState(CredentialVersionState.EXPIRED.name());
            signature.setEnabled(false);
            signature.setAppSecret(null);
            ArgumentAssert.isTrue(applicationSignatureRepository.updateById(signature),
                    "过期签名凭据更新失败");
            applicationRepository.clearApplicationDataCache(signature.getAppId());
            credentialCacheEvictService.evictByKey(
                    expiredKey.substring(0, separator), expiredKey.substring(separator + 1));
            count++;
        }
        return count;
    }

    /**
     * 校验管理端提交的签名配置，避免无效配置进入运行时验签链路。
     *
     * @param appId 业务应用标识
     * @param signAlgorithm 待保存的请求签名算法
     * @param appSecret 应用签名密钥，禁止输出到日志
     * @param keyVersion 当前签名密钥版本
     * @param excludeId 唯一性校验时排除的当前记录标识
     */
    private void validateSignatureConfiguration(String appId, String signAlgorithm, String appSecret,
            Integer keyVersion, Long excludeId) {
        String normalizedAppId = trim(appId);
        String normalizedAlgorithm = trim(signAlgorithm);
        String normalizedSecret = trim(appSecret);
        ArgumentAssert.notNull(applicationRepository.getByAppId(normalizedAppId), "应用数据不存在");
        ArgumentAssert.isTrue(SUPPORTED_SIGN_ALGORITHM.equals(normalizedAlgorithm), "签名算法【{}】暂不支持",
                normalizedAlgorithm);
        ArgumentAssert.isTrue(
                normalizedSecret != null && normalizedSecret.getBytes(StandardCharsets.UTF_8).length >= 32,
                "签名密钥长度至少32字节");
        ArgumentAssert.isTrue(keyVersion != null && keyVersion > 0, "签名密钥版本必须为正整数");
        LambdaQueryWrapper<ApplicationSignature> uniqueWrapper = new LambdaQueryWrapper<ApplicationSignature>()
            .eq(ApplicationSignature::getAppId, normalizedAppId);
        if (excludeId != null) {
            uniqueWrapper.ne(ApplicationSignature::getId, excludeId);
        }
        ArgumentAssert.isTrue(applicationSignatureRepository.count(uniqueWrapper) == 0, "应用【{}】已存在签名配置",
                normalizedAppId);
    }

    private void normalize(ApplicationSignature applicationSignature) {
        applicationSignature.setAppId(trim(applicationSignature.getAppId()));
        applicationSignature.setSignType(trim(applicationSignature.getSignType()));
        applicationSignature.setSignAlgorithm(trim(applicationSignature.getSignAlgorithm()));
        applicationSignature.setAppKey(trim(applicationSignature.getAppKey()));
        applicationSignature.setAppSecret(trim(applicationSignature.getAppSecret()));
        applicationSignature.setAlgorithmName(trim(applicationSignature.getAlgorithmName()));
        if (applicationSignature.getKeyVersion() == null) {
            applicationSignature.setKeyVersion(1);
        }
        applicationSignature.setVerifySign(null);
        applicationSignature.setAddSign(null);
    }

    private void maskSecret(ApplicationSignatureVO applicationSignatureVO) {
        if (applicationSignatureVO != null) {
            applicationSignatureVO
                .setAppSecret(ApplicationSignatureSecretMasker.mask(applicationSignatureVO.getAppSecret()));
        }
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

}
