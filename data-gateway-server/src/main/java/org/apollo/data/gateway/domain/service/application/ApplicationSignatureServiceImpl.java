package org.apollo.data.gateway.domain.service.application;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.application.ApplicationSignatureService;
import org.apollo.data.gateway.domain.convert.application.ApplicationSignatureConvert;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureDTO;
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
 * <p>
 * 应用签名配置 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApplicationSignatureServiceImpl implements ApplicationSignatureService {

    /**
     * 第一版 V3 仅开放 HMAC-SHA256，管理端保存时提前拒绝未支持算法。
     */
    private static final String SUPPORTED_SIGN_ALGORITHM =
            GatewaySignatureConstant.HMAC_SHA256_ALGORITHM;

    private final ApplicationSignatureRepository applicationSignatureRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicationSignatureKeyRepository applicationSignatureKeyRepository;
    private final Clock clock;

    /**
     * 分页条件查询
     *
     * @param applicationSignatureDto: 应用签名配置DTO对象
     * @param page:                    分页入参
     * @return Page<ApplicationSignatureVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<ApplicationSignatureVO> page(Page<ApplicationSignature> page, ApplicationSignatureDTO applicationSignatureDto) {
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
     * @param applicationSignatureDto: 应用签名配置DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(ApplicationSignatureDTO applicationSignatureDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param applicationSignatureDto: 应用签名配置DTO对象
     * @return ApplicationSignature
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApplicationSignature convertPageQueryApplicationSignature(ApplicationSignatureDTO applicationSignatureDto) {
        return ApplicationSignatureConvert.INSTANCE.convertApplicationSignature(applicationSignatureDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param applicationSignature: 应用签名配置
     * @param queryWrapper:         查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(ApplicationSignature applicationSignature, QueryWrapper<ApplicationSignature> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param applicationSignatureVOPage: 分页显示VO
     * @return Page<ApplicationSignature>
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
     * @param page: 分页显示VO
     * @return Page<ApplicationSignature>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApplicationSignatureVO> convertApplicationSignatureVoPage(Page<ApplicationSignature> page) {
        return ApplicationSignatureConvert.INSTANCE.convertApplicationSignatureVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param applicationSignatureDto: 应用签名配置DTO对象
     * @return List<ApplicationSignatureVO>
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
        List<ApplicationSignatureVO> applicationSignatureVoList = convertApplicationSignatureVoList(applicationSignatureList);
        return assignment(applicationSignatureVoList);
    }

    /**
     * 集合条件检查
     *
     * @param applicationSignatureDto: 应用签名配置DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(ApplicationSignatureDTO applicationSignatureDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param applicationSignatureDto: 应用签名配置DTO对象
     * @return Page<ApplicationSignature>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApplicationSignature convertApplicationSignatureListQuery(ApplicationSignatureDTO applicationSignatureDto) {
        return ApplicationSignatureConvert.INSTANCE.convertApplicationSignature(applicationSignatureDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param applicationSignature: 应用签名配置
     * @param queryWrapper:         查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(ApplicationSignature applicationSignature, QueryWrapper<ApplicationSignature> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param applicationSignatureList: 应用签名配置列表
     * @return List<ApplicationSignatureVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<ApplicationSignatureVO> convertApplicationSignatureVoList(List<ApplicationSignature> applicationSignatureList) {
        return ApplicationSignatureConvert.INSTANCE.convertApplicationSignatureVoList(applicationSignatureList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param applicationSignatureVoList: 应用签名配置VO列表
     * @return List<ApplicationSignature>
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
     * @param id: id
     * @return ApplicationSignatureVO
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
     * @param applicationSignature: 应用签名配置
     * @return ApplicationSignatureVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApplicationSignatureVO convertApplicationSignatureVo(ApplicationSignature applicationSignature) {
        return ApplicationSignatureConvert.INSTANCE.convertApplicationSignatureVo(applicationSignature);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param applicationSignatureVO: 应用签名配置VO
     * @return ApplicationSignature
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
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(ApplicationSignatureSaveDTO applicationSignatureSaveDto) {
        saveCheck(applicationSignatureSaveDto);
        ApplicationSignature applicationSignature = convertApplicationSignatureSaveModel(applicationSignatureSaveDto);
        normalize(applicationSignature);
        applicationRepository.clearApplicationDataCache(applicationSignature.getAppId());
        boolean saved = applicationSignatureRepository.save(applicationSignature);
        ArgumentAssert.isTrue(saved, "应用签名配置保存失败");
        saveCurrentSignatureKey(applicationSignature);
        return true;
    }

    /**
     * 保存检查
     *
     * @param applicationSignatureSaveDto: 应用签名配置保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(ApplicationSignatureSaveDTO applicationSignatureSaveDto) {
        if (applicationSignatureSaveDto.getKeyVersion() == null) {
            applicationSignatureSaveDto.setKeyVersion(1);
        }
        validateSignatureConfiguration(
                applicationSignatureSaveDto.getAppId(),
                applicationSignatureSaveDto.getSignAlgorithm(),
                applicationSignatureSaveDto.getAppSecret(),
                applicationSignatureSaveDto.getKeyVersion(),
                null);
    }

    /**
     * 新增模型转换
     *
     * @param applicationSignatureSaveDto: 应用签名配置保存Dto
     * @return ApplicationSignature
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApplicationSignature convertApplicationSignatureSaveModel(ApplicationSignatureSaveDTO applicationSignatureSaveDto) {
        return ApplicationSignatureConvert.INSTANCE.convertApplicationSignature(applicationSignatureSaveDto);
    }

    /**
     * 修改应用签名配置
     *
     * @param applicationSignatureUpdateDto 应用签名配置修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(ApplicationSignatureUpdateDTO applicationSignatureUpdateDto) {
        updateCheck(applicationSignatureUpdateDto);
        ApplicationSignature applicationSignature = convertUpdateApplicationSignatureModel(applicationSignatureUpdateDto);
        normalize(applicationSignature);
        LambdaUpdateWrapper<ApplicationSignature> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(applicationSignature, lambdaUpdateWrapper);
        applicationRepository.clearApplicationDataCache(applicationSignature.getAppId());
        boolean updated = applicationSignatureRepository.update(applicationSignature, lambdaUpdateWrapper);
        ArgumentAssert.isTrue(updated, "应用签名配置更新失败");
        upsertCurrentSignatureKey(applicationSignature);
        return true;
    }

    /**
     * 更新检查
     *
     * @param applicationSignatureUpdateDto: 应用签名配置更新对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(ApplicationSignatureUpdateDTO applicationSignatureUpdateDto) {
        if (applicationSignatureUpdateDto.getKeyVersion() == null) {
            applicationSignatureUpdateDto.setKeyVersion(1);
        }
        ApplicationSignature existingSignature =
                applicationSignatureRepository.getById(applicationSignatureUpdateDto.getId());
        ArgumentAssert.notNull(existingSignature, "应用签名配置不存在，无法更新");
        if (applicationSignatureUpdateDto.getKeyVersion() == null) {
            applicationSignatureUpdateDto.setKeyVersion(existingSignature.getKeyVersion());
        }
        ArgumentAssert.isTrue(applicationSignatureUpdateDto.getKeyVersion().equals(existingSignature.getKeyVersion()),
                "签名密钥版本变更必须使用密钥轮换功能");
        String effectiveSecret =
                ApplicationSignatureSecretMasker.isMasked(applicationSignatureUpdateDto.getAppSecret())
                        ? existingSignature.getAppSecret()
                        : applicationSignatureUpdateDto.getAppSecret();
        applicationSignatureUpdateDto.setAppSecret(effectiveSecret);
        validateSignatureConfiguration(
                applicationSignatureUpdateDto.getAppId(),
                applicationSignatureUpdateDto.getSignAlgorithm(),
                effectiveSecret,
                applicationSignatureUpdateDto.getKeyVersion(),
                applicationSignatureUpdateDto.getId());
    }

    /**
     * 构建修改条件
     *
     * @param applicationSignature: 应用签名配置
     * @param updateWrapper:        更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(ApplicationSignature applicationSignature, LambdaUpdateWrapper<ApplicationSignature> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(ApplicationSignature::getId, applicationSignature.getId());
    }

    /**
     * 修改模型转换
     *
     * @param applicationSignatureUpdateDto: 应用签名配置更新对象
     * @return ApplicationSignature
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public ApplicationSignature convertUpdateApplicationSignatureModel(ApplicationSignatureUpdateDTO applicationSignatureUpdateDto) {
        ArgumentAssert.notNull(applicationSignatureUpdateDto.getId(), "id不能为空");
        return ApplicationSignatureConvert.INSTANCE.convertApplicationSignature(applicationSignatureUpdateDto);
    }

    /**
     * 删除
     *
     * @param id: id
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        ApplicationSignature applicationSignature = applicationSignatureRepository.getById(id);
        ArgumentAssert.notNull(applicationSignature, "应用签名配置为空，无法删除");
        applicationRepository.clearApplicationDataCache(applicationSignature.getAppId());
        return applicationSignatureRepository.removeById(id);
    }

    @Override
    public ApplicationSignatureVO getByAppId(String appId) {
        ApplicationSignature applicationSignature = applicationSignatureRepository.getByAppId(appId);
        ApplicationSignatureVO applicationSignatureVo = convertApplicationSignatureVo(applicationSignature);
        return assignment(applicationSignatureVo);
    }

    /**
     * 校验管理端提交的签名配置，避免无效配置进入运行时验签链路。
     */
    private void validateSignatureConfiguration(String appId,
                                                String signAlgorithm,
                                                String appSecret,
                                                Integer keyVersion,
                                                Long excludeId) {
        String normalizedAppId = trim(appId);
        String normalizedAlgorithm = trim(signAlgorithm);
        String normalizedSecret = trim(appSecret);
        ArgumentAssert.notNull(applicationRepository.getByAppId(normalizedAppId), "应用数据不存在");
        ArgumentAssert.isTrue(SUPPORTED_SIGN_ALGORITHM.equals(normalizedAlgorithm),
                "签名算法【{}】暂不支持", normalizedAlgorithm);
        ArgumentAssert.isTrue(normalizedSecret != null
                        && normalizedSecret.getBytes(StandardCharsets.UTF_8).length >= 32,
                "签名密钥长度至少32字节");
        ArgumentAssert.isTrue(keyVersion != null && keyVersion > 0, "签名密钥版本必须为正整数");
        LambdaQueryWrapper<ApplicationSignature> uniqueWrapper = new LambdaQueryWrapper<ApplicationSignature>()
                .eq(ApplicationSignature::getAppId, normalizedAppId);
        if (excludeId != null) {
            uniqueWrapper.ne(ApplicationSignature::getId, excludeId);
        }
        ArgumentAssert.isTrue(applicationSignatureRepository.count(uniqueWrapper) == 0,
                "应用【{}】已存在签名配置", normalizedAppId);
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

    /**
     * 保存签名配置时同步创建首个 ACTIVE 密钥版本。
     */
    private void saveCurrentSignatureKey(ApplicationSignature signature) {
        boolean saved = applicationSignatureKeyRepository.save(new ApplicationSignatureKey()
                .setAppId(signature.getAppId())
                .setKeyVersion(signature.getKeyVersion())
                .setAlgorithm(signature.getSignAlgorithm())
                .setSecretKey(signature.getAppSecret())
                .setKeyType("SYMMETRIC")
                .setStatus(SignatureKeyStatus.ACTIVE.name())
                .setActivatedAt(LocalDateTime.now(clock)));
        ArgumentAssert.isTrue(saved, "应用签名密钥保存失败");
    }

    /**
     * 更新签名配置时保持当前版本密钥与配置一致，版本变更只能通过轮换接口完成。
     */
    private void upsertCurrentSignatureKey(ApplicationSignature signature) {
        ApplicationSignatureKey existingKey = applicationSignatureKeyRepository.findVerifiableKey(
                signature.getAppId(), signature.getKeyVersion(), LocalDateTime.now(clock));
        if (existingKey == null) {
            saveCurrentSignatureKey(signature);
            return;
        }
        boolean updated = applicationSignatureKeyRepository.update(
                new ApplicationSignatureKey()
                        .setAlgorithm(signature.getSignAlgorithm())
                        .setSecretKey(signature.getAppSecret())
                        .setKeyType("SYMMETRIC")
                        .setStatus(SignatureKeyStatus.ACTIVE.name()),
                new LambdaUpdateWrapper<ApplicationSignatureKey>()
                        .eq(ApplicationSignatureKey::getId, existingKey.getId()));
        ArgumentAssert.isTrue(updated, "应用签名密钥更新失败");
    }

    private void maskSecret(ApplicationSignatureVO applicationSignatureVO) {
        if (applicationSignatureVO != null) {
            applicationSignatureVO.setAppSecret(
                    ApplicationSignatureSecretMasker.mask(applicationSignatureVO.getAppSecret()));
        }
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }
}
