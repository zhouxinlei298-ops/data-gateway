package org.apollo.data.gateway.domain.service.system;

import java.util.List;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.application.service.system.SmsConfigService;
import org.apollo.data.gateway.domain.convert.SmsConfigConvert;
import org.apollo.data.gateway.domain.model.dto.system.SmsConfigDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsConfigSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsConfigUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.SmsConfigVO;
import org.apollo.data.gateway.domain.repository.system.SmsConfigRepository;
import org.apollo.data.gateway.domain.repository.system.SmsTemplateRepository;
import org.apollo.data.gateway.domain.repository.system.TenantSmsConfigRepository;
import org.apollo.data.gateway.domain.service.application.ApplicationSignatureSecretMasker;
import org.apollo.data.gateway.infrastructure.entity.system.SmsConfig;
import org.apollo.data.gateway.infrastructure.entity.system.SmsTemplate;
import org.apollo.data.gateway.infrastructure.entity.system.TenantSmsConfig;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * <p>
 * 短信配置 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 11:46:37
 * @see SmsConfigService
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SmsConfigServiceImpl implements SmsConfigService {

    private final SmsConfigRepository smsConfigRepository;

    private final SmsTemplateRepository smsTemplateRepository;

    private final TenantSmsConfigRepository tenantSmsConfigRepository;

    /**
     * 分页条件查询
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsConfigDto 短信配置DTO对象
     * @param page 分页入参
     * @return 匹配条件的分页查询结果
     */
    @Override
    public Page<SmsConfigVO> page(Page<SmsConfig> page, SmsConfigDTO smsConfigDto) {
        queryPageCheck(smsConfigDto);
        SmsConfig smsConfig = convertPageQuerySmsConfig(smsConfigDto);
        QueryWrapper<SmsConfig> queryWrapper = new QueryWrapper<>(smsConfig);
        buildPageQueryWrapper(smsConfig, queryWrapper);
        Page<SmsConfig> smsConfigPage = smsConfigRepository.page(page, queryWrapper);
        return assignment(convertSmsConfigVoPage(smsConfigPage));
    }

    /**
     * 分页条件检查
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsConfigDto 短信配置DTO对象
     */
    private void queryPageCheck(SmsConfigDTO smsConfigDto) {

    }

    /**
     * 分页查询模型转换
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsConfigDto 短信配置DTO对象
     * @return 转换后的SmsConfig 对象
     */
    private SmsConfig convertPageQuerySmsConfig(SmsConfigDTO smsConfigDto) {
        return SmsConfigConvert.INSTANCE.convertSmsConfig(smsConfigDto);
    }

    /**
     * 构建分页查询条件
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsConfig 短信配置
     * @param queryWrapper 查询Wrapper
     */
    private void buildPageQueryWrapper(SmsConfig smsConfig, QueryWrapper<SmsConfig> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsConfigVOPage 分页显示VO
     * @return 完成字段补充后的分页记录
     */
    private Page<SmsConfigVO> assignment(Page<SmsConfigVO> smsConfigVOPage) {

        return smsConfigVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param page 分页显示VO
     * @return 转换后的Page<SmsConfigVO> 对象
     */
    private Page<SmsConfigVO> convertSmsConfigVoPage(Page<SmsConfig> page) {
        return SmsConfigConvert.INSTANCE.convertSmsConfigVoPage(page);
    }

    /**
     * 集合条件查询
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsConfigDto 短信配置DTO对象
     * @return 匹配条件的记录列表
     */
    @Override
    public List<SmsConfigVO> list(SmsConfigDTO smsConfigDto) {
        queryListCheck(smsConfigDto);
        SmsConfig smsConfig = convertSmsConfigListQuery(smsConfigDto);
        QueryWrapper<SmsConfig> queryWrapper = new QueryWrapper<>(smsConfig);
        buildListQueryWrapper(smsConfig, queryWrapper);
        List<SmsConfig> smsConfigList = smsConfigRepository.list(queryWrapper);
        List<SmsConfigVO> smsConfigVoList = convertSmsConfigVoList(smsConfigList);
        return assignment(smsConfigVoList);
    }

    /**
     * 集合条件检查
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsConfigDto 短信配置DTO对象
     */
    private void queryListCheck(SmsConfigDTO smsConfigDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsConfigDto 短信配置DTO对象
     * @return 转换后的SmsConfig 对象
     */
    private SmsConfig convertSmsConfigListQuery(SmsConfigDTO smsConfigDto) {
        return SmsConfigConvert.INSTANCE.convertSmsConfig(smsConfigDto);
    }

    /**
     * 构建列表查询条件
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsConfig 短信配置
     * @param queryWrapper 查询Wrapper
     */
    private void buildListQueryWrapper(SmsConfig smsConfig, QueryWrapper<SmsConfig> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsConfigList 短信配置列表
     * @return 转换后的List<SmsConfigVO> 对象
     */
    public List<SmsConfigVO> convertSmsConfigVoList(List<SmsConfig> smsConfigList) {
        return SmsConfigConvert.INSTANCE.convertSmsConfigVoList(smsConfigList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsConfigVoList 短信配置VO列表
     * @return 匹配条件的记录列表
     */
    private List<SmsConfigVO> assignment(List<SmsConfigVO> smsConfigVoList) {

        return smsConfigVoList;
    }

    /**
     * 单条条件查询
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param id 记录标识
     * @return 短信配置详情，不包含明文 Secret
     */
    @Override
    public SmsConfigVO getById(Long id) {
        SmsConfig smsConfig = smsConfigRepository.getById(id);
        SmsConfigVO smsConfigVo = convertSmsConfigVo(smsConfig);
        return assignment(smsConfigVo);
    }

    /**
     * 详情显示模型转换
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsConfig 短信配置
     * @return 转换后的SmsConfigVO 对象
     */
    private SmsConfigVO convertSmsConfigVo(SmsConfig smsConfig) {
        return SmsConfigConvert.INSTANCE.convertSmsConfigVo(smsConfig);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsConfigVO 短信配置VO
     * @return 短信配置详情，不包含明文 Secret
     */
    private SmsConfigVO assignment(SmsConfigVO smsConfigVO) {

        return smsConfigVO;
    }

    /**
     * 新增短信配置
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsConfigSaveDto 短信配置新增对象
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300,
            rollbackFor = Exception.class)
    public boolean save(SmsConfigSaveDTO smsConfigSaveDto) {
        saveCheck(smsConfigSaveDto);
        SmsConfig smsConfig = convertSmsConfigSaveModel(smsConfigSaveDto);
        smsConfig.setId(null);
        smsConfig.setConfigVersion(1L);
        return smsConfigRepository.save(smsConfig);
    }

    /**
     * 保存检查
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsConfigSaveDto 短信配置保存Dto
     */
    private void saveCheck(SmsConfigSaveDTO smsConfigSaveDto) {
        assertSecretNotMasked(smsConfigSaveDto.getAccessKeySecret());
        validateProvider(smsConfigSaveDto.getProvider(), smsConfigSaveDto.getSdkAppId(), smsConfigSaveDto.getRegion(),
                smsConfigSaveDto.getEndpoint());
        assertConfigCodeUnique(smsConfigSaveDto.getConfigCode(), null);
    }

    /**
     * 新增模型转换
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsConfigSaveDto 短信配置保存Dto
     * @return 转换后的SmsConfig 对象
     */
    private SmsConfig convertSmsConfigSaveModel(SmsConfigSaveDTO smsConfigSaveDto) {
        return SmsConfigConvert.INSTANCE.convertSmsConfig(smsConfigSaveDto);
    }

    /**
     * 修改短信配置
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsConfigUpdateDto 短信配置修改Dto
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300,
            rollbackFor = Exception.class)
    public boolean updateById(SmsConfigUpdateDTO smsConfigUpdateDto) {
        updateCheck(smsConfigUpdateDto);
        SmsConfig smsConfig = convertUpdateSmsConfigModel(smsConfigUpdateDto);
        if (StringUtils.isBlank(smsConfig.getAccessKeySecret())) {
            smsConfig.setAccessKeySecret(null);
        }
        smsConfig.setCreatedAt(null);
        smsConfig.setCreatedBy(null);
        assertSecretNotMasked(smsConfig.getAccessKeySecret());
        smsConfig.setConfigVersion(null);
        LambdaUpdateWrapper<SmsConfig> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(smsConfig, lambdaUpdateWrapper);
        lambdaUpdateWrapper.setSql("config_version = config_version + 1");
        if ("ALIYUN".equals(smsConfig.getProvider())) {
            lambdaUpdateWrapper.set(SmsConfig::getSdkAppId, null).set(SmsConfig::getRegion, null);
        }
        else {
            lambdaUpdateWrapper.set(SmsConfig::getEndpoint, null);
        }
        return smsConfigRepository.update(smsConfig, lambdaUpdateWrapper);
    }

    /**
     * 更新检查
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsConfigUpdateDto 短信配置更新对象
     */
    private void updateCheck(SmsConfigUpdateDTO smsConfigUpdateDto) {
        SmsConfig existing = smsConfigRepository.getById(smsConfigUpdateDto.getId());
        ArgumentAssert.notNull(existing, "短信配置不存在");
        validateProvider(smsConfigUpdateDto.getProvider(), smsConfigUpdateDto.getSdkAppId(),
                smsConfigUpdateDto.getRegion(), smsConfigUpdateDto.getEndpoint());
        assertConfigCodeUnique(smsConfigUpdateDto.getConfigCode(), smsConfigUpdateDto.getId());
    }

    /**
     * 拒绝把展示掩码写回密钥字段；仅在判断时去除空白，不修改真实密钥。
     *
     * @param secret 待新增或更新的密钥；更新时可为空以保留原值
     */
    private void assertSecretNotMasked(String secret) {
        ArgumentAssert.isTrue(!ApplicationSignatureSecretMasker.isMasked(StringUtils.trimToNull(secret)),
                "不能使用掩码作为Secret");
    }

    private void assertConfigCodeUnique(String configCode, Long excludeId) {
        Long count = smsConfigRepository.count(Wrappers.<SmsConfig>lambdaQuery()
            .eq(SmsConfig::getConfigCode, configCode)
            .ne(excludeId != null, SmsConfig::getId, excludeId));
        ArgumentAssert.isTrue(count == 0, "短信配置编码已存在");
    }

    private void validateProvider(String provider, String sdkAppId, String region, String endpoint) {
        ArgumentAssert.isTrue("ALIYUN".equals(provider) || "TENCENT".equals(provider), "不支持的短信厂商");
        if ("TENCENT".equals(provider)) {
            ArgumentAssert.isTrue(StringUtils.isNotBlank(sdkAppId), "腾讯云SmsSdkAppId不能为空");
            ArgumentAssert.isTrue(StringUtils.isNotBlank(region), "腾讯云地域不能为空");
        }
        else if ("ALIYUN".equals(provider)) {
            ArgumentAssert.isTrue(StringUtils.isNotBlank(endpoint), "阿里云Endpoint不能为空");
            ArgumentAssert.isTrue(StringUtils.isBlank(sdkAppId), "阿里云配置不能填写腾讯云SmsSdkAppId");
        }
    }

    /**
     * 构建修改条件
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsConfig 短信配置
     * @param updateWrapper 更新Wrapper
     */
    private void buildUpdateWrapper(SmsConfig smsConfig, LambdaUpdateWrapper<SmsConfig> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(SmsConfig::getId, smsConfig.getId());
    }

    /**
     * 修改模型转换
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsConfigUpdateDto 短信配置更新对象
     * @return 转换后的SmsConfig 对象
     */
    public SmsConfig convertUpdateSmsConfigModel(SmsConfigUpdateDTO smsConfigUpdateDto) {
        ArgumentAssert.notNull(smsConfigUpdateDto.getId(), "id不能为空");
        return SmsConfigConvert.INSTANCE.convertSmsConfig(smsConfigUpdateDto);
    }

    /**
     * 删除
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param id 记录标识
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300,
            rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        ArgumentAssert.notNull(smsConfigRepository
            .getOne(Wrappers.<SmsConfig>lambdaQuery().eq(SmsConfig::getId, id).last("FOR UPDATE")), "短信配置不存在");
        Long templateCount = smsTemplateRepository
            .count(Wrappers.<SmsTemplate>lambdaQuery().eq(SmsTemplate::getSmsConfigId, id));
        Long mountCount = tenantSmsConfigRepository
            .count(Wrappers.<TenantSmsConfig>lambdaQuery().eq(TenantSmsConfig::getSmsConfigId, id));
        ArgumentAssert.isTrue(templateCount == 0, "短信配置已被模板引用，不能删除");
        ArgumentAssert.isTrue(mountCount == 0, "短信配置已被租户挂载，不能删除");
        return smsConfigRepository.removeById(id);
    }

}
