package org.apollo.data.gateway.domain.service.application;

import cn.hutool.core.io.IoUtil;
import com.alibaba.fastjson.JSONArray;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.lock.annotation.DistributedLock;
import com.github.sparkzxl.core.util.ArgumentAssert;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.compress.utils.FileNameUtils;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.application.service.application.ApplicationService;
import org.apollo.data.gateway.domain.convert.application.ApplicationConvert;
import org.apollo.data.gateway.domain.convert.application.ApplicationCryptoConvert;
import org.apollo.data.gateway.domain.convert.application.ApplicationSignatureConvert;
import org.apollo.data.gateway.domain.convert.application.EnvironmentVariableConvert;
import org.apollo.data.gateway.domain.convert.system.IpAccessRuleConvert;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.*;
import org.apollo.data.gateway.domain.repository.application.ApplicationCryptoRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationSignatureRepository;
import org.apollo.data.gateway.domain.repository.application.EnvironmentVariableRepository;
import org.apollo.data.gateway.domain.repository.system.IpAccessRuleRepository;
import org.apollo.data.gateway.domain.repository.system.SegmentSequenceRepository;
import org.apollo.data.gateway.infrastructure.framework.enums.ImportModeEnum;
import org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockFailureStrategy;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationCrypto;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignature;
import org.apollo.data.gateway.infrastructure.entity.application.EnvironmentVariable;
import org.apollo.data.gateway.infrastructure.entity.system.IpAccessRule;
import org.apollo.data.gateway.infrastructure.framework.web.JsonExportResponseWriter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 应用信息 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApplicationServiceImpl implements ApplicationService {

    /**
     * 应用链路独有导入方式：仅更新应用主体，不影响签名等子配置；未纳入 ImportModeEnum。
     */
    private static final String IMPORT_MODE_COVER = "COVER";

    private final ApplicationRepository applicationRepository;
    private final ApplicationCryptoRepository applicationCryptoRepository;
    private final ApplicationSignatureRepository applicationSignatureRepository;
    private final EnvironmentVariableRepository environmentVariableRepository;
    private final IpAccessRuleRepository ipAccessRuleRepository;
    private final SegmentSequenceRepository segmentSequenceRepository;

    /**
     * 分页条件查询
     *
     * @param applicationDto: 应用信息DTO对象
     * @param page:           分页入参
     * @return Page<ApplicationVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<ApplicationVO> page(Page<Application> page, ApplicationDTO applicationDto) {
        queryPageCheck(applicationDto);
        Application application = convertPageQueryApplication(applicationDto);
        QueryWrapper<Application> queryWrapper = new QueryWrapper<>(application);
        buildPageQueryWrapper(application, queryWrapper);
        Page<Application> applicationPage = applicationRepository.page(page, queryWrapper);
        return assignment(convertApplicationVoPage(applicationPage));
    }

    /**
     * 分页条件检查
     *
     * @param applicationDto: 应用信息DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(ApplicationDTO applicationDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param applicationDto: 应用信息DTO对象
     * @return Application
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Application convertPageQueryApplication(ApplicationDTO applicationDto) {
        return ApplicationConvert.INSTANCE.convertApplication(applicationDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param application:  应用信息
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(Application application, QueryWrapper<Application> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param applicationVOPage: 分页显示VO
     * @return Page<Application>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApplicationVO> assignment(Page<ApplicationVO> applicationVOPage) {
        applicationVOPage.getRecords().forEach(applicationVO -> {
        });
        return applicationVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<Application>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApplicationVO> convertApplicationVoPage(Page<Application> page) {
        return ApplicationConvert.INSTANCE.convertApplicationVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param applicationDto: 应用信息DTO对象
     * @return List<ApplicationVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public List<ApplicationVO> list(ApplicationDTO applicationDto) {
        queryListCheck(applicationDto);
        Application application = convertApplicationListQuery(applicationDto);
        QueryWrapper<Application> queryWrapper = new QueryWrapper<>(application);
        buildListQueryWrapper(application, queryWrapper);
        List<Application> applicationList = applicationRepository.list(queryWrapper);
        List<ApplicationVO> applicationVoList = convertApplicationVoList(applicationList);
        return assignment(applicationVoList);
    }

    /**
     * 集合条件检查
     *
     * @param applicationDto: 应用信息DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(ApplicationDTO applicationDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param applicationDto: 应用信息DTO对象
     * @return Page<Application>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Application convertApplicationListQuery(ApplicationDTO applicationDto) {
        return ApplicationConvert.INSTANCE.convertApplication(applicationDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param application:  应用信息
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(Application application, QueryWrapper<Application> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param applicationList: 应用信息列表
     * @return List<ApplicationVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<ApplicationVO> convertApplicationVoList(List<Application> applicationList) {
        return ApplicationConvert.INSTANCE.convertApplicationVoList(applicationList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param applicationVoList: 应用信息VO列表
     * @return List<Application>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private List<ApplicationVO> assignment(List<ApplicationVO> applicationVoList) {
        applicationVoList.forEach(applicationVO -> {
        });
        return applicationVoList;
    }

    /**
     * 详情显示模型转换
     *
     * @param application: 应用信息
     * @return ApplicationVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApplicationVO convertApplicationVo(Application application) {
        return ApplicationConvert.INSTANCE.convertApplicationVo(application);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param applicationVO: 应用信息VO
     * @return Application
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApplicationVO assignment(ApplicationVO applicationVO) {
        return applicationVO;
    }

    @Override
    public ApplicationVO getByAppId(String appId) {
        Application application = applicationRepository.getByAppId(appId);
        ApplicationVO applicationVo = convertApplicationVo(application);
        return assignment(applicationVo);
    }

    /**
     * 新增应用信息
     *
     * @param applicationSaveDto 应用信息新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @DistributedLock(
            name = "application-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).applicationKey(T(com.github.sparkzxl.core.context.RequestLocalContextHolder).getTenantId())",
            expire = 30_000,
            acquireTimeout = 3_000,
            failureStrategy = ManagementLockFailureStrategy.class
    )
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(ApplicationSaveDTO applicationSaveDto) {
        saveCheck(applicationSaveDto);
        Application application = convertApplicationSaveModel(applicationSaveDto);
        BigDecimal segmentSequenceId = segmentSequenceRepository.getSegmentSequenceId("application");
        String applicationId = "AP".concat(String.valueOf(segmentSequenceId));
        application.setAppId(applicationId);
        return applicationRepository.save(application);
    }

    /**
     * 保存检查
     *
     * @param applicationSaveDto: 应用信息保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(ApplicationSaveDTO applicationSaveDto) {
        String appType = applicationSaveDto.getAppType();
        long count = applicationRepository.count(new LambdaQueryWrapper<Application>().eq(Application::getAppType, appType));
        ArgumentAssert.isTrue(count == 0, "应用类型【{}】重复", appType);
    }

    /**
     * 新增模型转换
     *
     * @param applicationSaveDto: 应用信息保存Dto
     * @return Application
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Application convertApplicationSaveModel(ApplicationSaveDTO applicationSaveDto) {
        return ApplicationConvert.INSTANCE.convertApplication(applicationSaveDto);
    }

    /**
     * 修改应用信息
     *
     * @param applicationUpdateDto 应用信息修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @DistributedLock(
            name = "application-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).applicationKey(T(com.github.sparkzxl.core.context.RequestLocalContextHolder).getTenantId())",
            expire = 30_000,
            acquireTimeout = 3_000,
            failureStrategy = ManagementLockFailureStrategy.class
    )
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(ApplicationUpdateDTO applicationUpdateDto) {
        Application original = updateCheck(applicationUpdateDto);
        Application application = convertUpdateApplicationModel(applicationUpdateDto);
        LambdaUpdateWrapper<Application> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(application, lambdaUpdateWrapper);
        boolean updated = applicationRepository.update(application, lambdaUpdateWrapper);
        // 缓存失效移到事务提交后：提交前清理会被并发读回填旧值，提交后旧值继续命中（长TTL）；
        // 清理键用原记录的租户与应用ID，不依赖请求上下文
        registerApplicationCacheInvalidation(original.getTenantId(), original.getAppId());
        return updated;
    }

    /**
     * 更新检查
     *
     * @param applicationUpdateDto: 应用信息更新对象
     * @return 校验通过后的原记录
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Application updateCheck(ApplicationUpdateDTO applicationUpdateDto) {
        Application original = applicationRepository.getById(applicationUpdateDto.getId());
        ArgumentAssert.notNull(original, "应用数据不存在");
        // appId 是API、转换任务、签名/加密配置关联的业务键，禁止修改，否则缓存键错位且引用悬空
        ArgumentAssert.isTrue(Objects.equals(original.getAppId(), applicationUpdateDto.getAppId()), "应用ID不允许修改");
        String appType = applicationUpdateDto.getAppType();
        long count = applicationRepository.count(new LambdaQueryWrapper<Application>().ne(Application::getId, applicationUpdateDto.getId())
                .eq(Application::getAppType, appType));
        ArgumentAssert.isTrue(count == 0, "应用类型【{}】重复", appType);
        return original;
    }

    /**
     * 构建修改条件
     *
     * @param application:   应用信息
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(Application application, LambdaUpdateWrapper<Application> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(Application::getId, application.getId());
    }

    /**
     * 注册提交后的应用缓存失效：事务提交成功后按键清理，避免提交前清理被并发读回填旧值。
     *
     * @param tenantId 租户ID
     * @param appId    应用ID
     */
    private void registerApplicationCacheInvalidation(String tenantId, String appId) {
        Runnable cacheInvalidation = () -> {
            try {
                applicationRepository.clearApplicationCache(tenantId, appId);
            } catch (Exception ex) {
                log.error("提交后清理应用缓存失败：tenantId={}, appId={}", tenantId, appId, ex);
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    cacheInvalidation.run();
                }
            });
        } else {
            cacheInvalidation.run();
        }
    }

    /**
     * 修改模型转换
     *
     * @param applicationUpdateDto: 应用信息更新对象
     * @return Application
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public Application convertUpdateApplicationModel(ApplicationUpdateDTO applicationUpdateDto) {
        ArgumentAssert.notNull(applicationUpdateDto.getId(), "id不能为空");
        return ApplicationConvert.INSTANCE.convertApplication(applicationUpdateDto);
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
    @DistributedLock(
            name = "application-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).applicationKey(T(com.github.sparkzxl.core.context.RequestLocalContextHolder).getTenantId())",
            expire = 30_000,
            acquireTimeout = 3_000,
            failureStrategy = ManagementLockFailureStrategy.class
    )
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        Application application = applicationRepository.getById(id);
        ArgumentAssert.notNull(application, "应用数据不存在，无法删除");
        boolean removed = applicationRepository.removeById(id);
        if (removed) {
            // 用删除前快照（tenantId/appId）注册提交后清理，避免删除提交前被并发读回填
            registerApplicationCacheInvalidation(application.getTenantId(), application.getAppId());
        }
        return removed;
    }

    /**
     * Excel导入
     *
     * @param multipartFile: 文件
     * @return Integer
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @DistributedLock(
            name = "application-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).applicationKey(T(com.github.sparkzxl.core.context.RequestLocalContextHolder).getTenantId())",
            expire = 360_000,
            acquireTimeout = 3_000,
            failureStrategy = ManagementLockFailureStrategy.class
    )
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public Integer importExcel(MultipartFile multipartFile, String importMode, Boolean generateAppId) throws IOException {
        RequestLocalContextHolder.setName("system");
        String originalFilename = multipartFile.getOriginalFilename();
        String extension = FileNameUtils.getExtension(originalFilename);
        ArgumentAssert.isTrue("json".equals(extension), "不是json文件,校验失败");
        boolean fullImport = isFullImport(importMode, generateAppId);
        boolean coverImport = isCoverImport(importMode, generateAppId);
        ArgumentAssert.isTrue(fullImport || coverImport, "导入方式不正确");
        String applicationJson = IoUtil.read(multipartFile.getInputStream(), StandardCharsets.UTF_8);
        List<ApplicationExportVO> applicationExportVoList = JSONArray.parseArray(applicationJson, ApplicationExportVO.class);
        List<Application> finalApplicationList = Lists.newArrayList();
        List<ApplicationCrypto> finalApplicationCryptoList = Lists.newArrayList();
        List<ApplicationSignature> finalApplicationSignatureList = Lists.newArrayList();
        List<EnvironmentVariable> finalEnvironmentVariableList = Lists.newArrayList();
        List<IpAccessRule> finalIpAccessRuleList = Lists.newArrayList();
        for (ApplicationExportVO applicationExportVo : applicationExportVoList) {
            String appId;
            if (fullImport) {
                BigDecimal segmentSequenceId = segmentSequenceRepository.getSegmentSequenceId("application");
                appId = "AP".concat(String.valueOf(segmentSequenceId));
            } else {
                appId = applicationExportVo.getAppId();
                ArgumentAssert.notEmpty(appId, "应用Id不能为空");
            }
            Application application = new Application();
            application.setAppId(appId);
            application.setAppType(applicationExportVo.getAppType());
            application.setAppName(applicationExportVo.getAppName());
            application.setDescription(applicationExportVo.getDescription());
            application.setEndpoint(applicationExportVo.getEndpoint());
            application.setRpcType(applicationExportVo.getRpcType());
            application.setStatus(Boolean.TRUE);
            finalApplicationList.add(application);
            ApplicationCryptoExportVO crypto = applicationExportVo.getCrypto();
            if (ObjectUtils.isNotEmpty(crypto)) {
                ApplicationCrypto applicationCrypto = new ApplicationCrypto();
                applicationCrypto.setAppId(appId);
                applicationCrypto.setCryptoType(crypto.getCryptoType());
                applicationCrypto.setAlgorithmName(crypto.getAlgorithmName());
                applicationCrypto.setCryptoKey(crypto.getCryptoKey());
                applicationCrypto.setCryptoIv(crypto.getCryptoIv());
                applicationCrypto.setPublicKey(crypto.getPublicKey());
                applicationCrypto.setPrivateKey(crypto.getPrivateKey());
                applicationCrypto.setKeyExpireTime(crypto.getKeyExpireTime());
                finalApplicationCryptoList.add(applicationCrypto);
            }
            ApplicationSignatureExportVO signature = applicationExportVo.getSignature();
            // 导出中的签名密钥已脱敏；导入时不落库，需在新环境单独配置真实密钥。
            if (ObjectUtils.isNotEmpty(signature)
                    && !ApplicationSignatureSecretMasker.isMasked(signature.getAppSecret())
                    && ObjectUtils.isNotEmpty(signature.getAppSecret())) {
                ApplicationSignature applicationSignature = new ApplicationSignature();
                applicationSignature.setAppId(appId);
                applicationSignature.setSignType(signature.getSignType());
                applicationSignature.setSignAlgorithm(signature.getSignAlgorithm());
                applicationSignature.setAppKey(signature.getAppKey());
                applicationSignature.setAppSecret(signature.getAppSecret());
                applicationSignature.setAlgorithmName(signature.getAlgorithmName());
                applicationSignature.setKeyVersion(signature.getKeyVersion());
                finalApplicationSignatureList.add(applicationSignature);
            }
            List<EnvironmentVariableExportVO> environmentVariableList = applicationExportVo.getEnvironmentVariableList();
            if (CollectionUtils.isNotEmpty(environmentVariableList)) {
                for (EnvironmentVariableExportVO environmentVariableExportVo : environmentVariableList) {
                    EnvironmentVariable environmentVariable = new EnvironmentVariable();
                    environmentVariable.setAppId(appId);
                    environmentVariable.setAppType(applicationExportVo.getAppType());
                    environmentVariable.setAppName(applicationExportVo.getAppName());
                    environmentVariable.setVariableKey(environmentVariableExportVo.getVariableKey());
                    environmentVariable.setVariableName(environmentVariableExportVo.getVariableName());
                    environmentVariable.setVariableValue(environmentVariableExportVo.getVariableValue());
                    environmentVariable.setValueType(environmentVariableExportVo.getValueType());
                    environmentVariable.setGeneratorExpr(environmentVariableExportVo.getGeneratorExpr());
                    environmentVariable.setRequired(environmentVariableExportVo.getRequired());
                    environmentVariable.setDescription(environmentVariableExportVo.getDescription());
                    environmentVariable.setVersion(environmentVariableExportVo.getVersion());
                    environmentVariable.setStatus(Boolean.TRUE);
                    finalEnvironmentVariableList.add(environmentVariable);
                }

            }
            List<IpAccessRuleExportVO> ipAccessRuleList = applicationExportVo.getIpAccessRuleList();
            if (CollectionUtils.isNotEmpty(ipAccessRuleList)) {
                for (IpAccessRuleExportVO ipAccessRuleExportVo : ipAccessRuleList) {
                    IpAccessRule ipAccessRule = new IpAccessRule();
                    ipAccessRule.setAppId(appId);
                    ipAccessRule.setAppName(applicationExportVo.getAppName());
                    ipAccessRule.setProtocol(ipAccessRuleExportVo.getProtocol());
                    ipAccessRule.setCidrIp(ipAccessRuleExportVo.getCidrIp());
                    ipAccessRule.setPort(ipAccessRuleExportVo.getPort());
                    ipAccessRule.setDescription(ipAccessRuleExportVo.getDescription());
                    ipAccessRule.setStatus(ObjectUtils.defaultIfNull(ipAccessRuleExportVo.getStatus(), Boolean.TRUE));
                    finalIpAccessRuleList.add(ipAccessRule);
                }
            }
        }
        saveImportedApplicationData(fullImport,
                finalApplicationList,
                finalApplicationCryptoList,
                finalApplicationSignatureList,
                finalEnvironmentVariableList,
                finalIpAccessRuleList);
        return finalApplicationList.size();
    }

    private boolean isFullImport(String importMode, Boolean generateAppId) {
        if (ObjectUtils.isEmpty(importMode)) {
            return ObjectUtils.isEmpty(generateAppId) || Boolean.TRUE.equals(generateAppId);
        }
        return ImportModeEnum.FULL_COVER.getCode().equals(importMode);
    }

    private boolean isCoverImport(String importMode, Boolean generateAppId) {
        if (ObjectUtils.isEmpty(importMode)) {
            return Boolean.FALSE.equals(generateAppId);
        }
        return ImportModeEnum.UPDATE_COVER.getCode().equals(importMode) || IMPORT_MODE_COVER.equals(importMode);
    }

    private void saveImportedApplicationData(boolean fullImport,
                                             List<Application> applicationList,
                                             List<ApplicationCrypto> applicationCryptoList,
                                             List<ApplicationSignature> applicationSignatureList,
                                             List<EnvironmentVariable> environmentVariableList,
                                             List<IpAccessRule> ipAccessRuleList) {
        if (fullImport) {
            clearAllImportedApplications();
            saveNewImportedApplicationData(applicationList, applicationCryptoList, applicationSignatureList, environmentVariableList, ipAccessRuleList);
            return;
        }
        coverImportedApplicationData(applicationList, applicationCryptoList, applicationSignatureList, environmentVariableList, ipAccessRuleList);
    }

    private void clearAllImportedApplications() {
        String tenantId = RequestLocalContextHolder.getTenantId();
        applicationRepository.deleteByTenantId(tenantId);
        applicationCryptoRepository.deleteByTenantId(tenantId);
        applicationSignatureRepository.deleteByTenantId(tenantId);
        environmentVariableRepository.deleteByTenantId(tenantId);
        ipAccessRuleRepository.deleteByTenantId(tenantId);
    }

    private void coverImportedApplicationData(List<Application> applicationList,
                                              List<ApplicationCrypto> applicationCryptoList,
                                              List<ApplicationSignature> applicationSignatureList,
                                              List<EnvironmentVariable> environmentVariableList,
                                              List<IpAccessRule> ipAccessRuleList) {
        List<Application> finalSaveApplicationList = Lists.newArrayList();
        List<Application> finalUpdateApplicationList = Lists.newArrayList();
        // ME-3 覆盖导入：一次 IN 查询现有应用后按 appId 索引，替代逐条 getOne
        List<String> importAppIds = applicationList.stream().map(Application::getAppId).distinct().toList();
        Map<String, Application> existingApplicationMap = applicationRepository.list(new LambdaQueryWrapper<Application>()
                .eq(Application::getTenantId, RequestLocalContextHolder.getTenantId())
                .in(Application::getAppId, importAppIds))
                .stream()
                .collect(Collectors.toMap(Application::getAppId, Function.identity(), (first, second) -> first));
        for (Application importedApplication : applicationList) {
            Application matchedApplication = existingApplicationMap.get(importedApplication.getAppId());
            if (ObjectUtils.isEmpty(matchedApplication)) {
                finalSaveApplicationList.add(importedApplication);
                continue;
            }
            importedApplication.setId(matchedApplication.getId());
            finalUpdateApplicationList.add(importedApplication);
        }
        clearImportedApplicationConfigs(applicationList.stream().map(Application::getAppId).distinct().toList());
        if (CollectionUtils.isNotEmpty(finalSaveApplicationList)) {
            applicationRepository.saveBatch(finalSaveApplicationList);
        }
        if (CollectionUtils.isNotEmpty(finalUpdateApplicationList)) {
            applicationRepository.updateBatchById(finalUpdateApplicationList);
        }
        saveImportedApplicationConfigs(applicationCryptoList, applicationSignatureList, environmentVariableList, ipAccessRuleList);
    }

    private void clearImportedApplicationConfigs(List<String> appIds) {
        if (CollectionUtils.isEmpty(appIds)) {
            return;
        }
        String tenantId = RequestLocalContextHolder.getTenantId();
        applicationCryptoRepository.remove(new LambdaQueryWrapper<ApplicationCrypto>()
                .eq(ApplicationCrypto::getTenantId, tenantId)
                .in(ApplicationCrypto::getAppId, appIds));
        applicationSignatureRepository.remove(new LambdaQueryWrapper<ApplicationSignature>()
                .eq(ApplicationSignature::getTenantId, tenantId)
                .in(ApplicationSignature::getAppId, appIds));
        environmentVariableRepository.remove(new LambdaQueryWrapper<EnvironmentVariable>()
                .eq(EnvironmentVariable::getTenantId, tenantId)
                .in(EnvironmentVariable::getAppId, appIds));
        ipAccessRuleRepository.remove(new LambdaQueryWrapper<IpAccessRule>()
                .eq(IpAccessRule::getTenantId, tenantId)
                .in(IpAccessRule::getAppId, appIds));
        appIds.forEach(appId -> {
            applicationRepository.clearApplicationCache(tenantId, appId);
            environmentVariableRepository.clearEnvironmentVariableCache(appId);
            ipAccessRuleRepository.clearIpAccessRuleCache(appId);
        });
    }

    private void saveNewImportedApplicationData(List<Application> applicationList,
                                                List<ApplicationCrypto> applicationCryptoList,
                                                List<ApplicationSignature> applicationSignatureList,
                                                List<EnvironmentVariable> environmentVariableList,
                                                List<IpAccessRule> ipAccessRuleList) {
        if (CollectionUtils.isNotEmpty(applicationList)) {
            applicationRepository.saveBatch(applicationList);
        }
        saveImportedApplicationConfigs(applicationCryptoList, applicationSignatureList, environmentVariableList, ipAccessRuleList);
    }

    private void saveImportedApplicationConfigs(List<ApplicationCrypto> applicationCryptoList,
                                                List<ApplicationSignature> applicationSignatureList,
                                                List<EnvironmentVariable> environmentVariableList,
                                                List<IpAccessRule> ipAccessRuleList) {
        if (CollectionUtils.isNotEmpty(applicationCryptoList)) {
            applicationCryptoRepository.saveBatch(applicationCryptoList);
        }
        if (CollectionUtils.isNotEmpty(applicationSignatureList)) {
            applicationSignatureRepository.saveBatch(applicationSignatureList);
        }
        if (CollectionUtils.isNotEmpty(environmentVariableList)) {
            environmentVariableRepository.saveBatch(environmentVariableList);
        }
        if (CollectionUtils.isNotEmpty(ipAccessRuleList)) {
            ipAccessRuleRepository.saveBatch(ipAccessRuleList);
        }
    }

    /**
     * Excel导出
     *
     * @param applicationDto 应用信息导出DTO
     * @param response       http response
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @SneakyThrows(IOException.class)
    public void exportData(ApplicationDTO applicationDto, HttpServletResponse response) {
        Application application = ApplicationConvert.INSTANCE.convertApplication(applicationDto);
        List<Application> applicationList = applicationRepository.list(new QueryWrapper<>(application));
        List<ApplicationExportVO> applicationExportVoList = Lists.newArrayList();
        if (CollectionUtils.isNotEmpty(applicationList)) {
            // ME-3 批量导出：四类子配置各按 appId 集合一次 IN 查询后分组，替代逐应用 4 类查询
            List<String> appIds = applicationList.stream().map(Application::getAppId).distinct().toList();
            Map<String, ApplicationCrypto> applicationCryptoMap = applicationCryptoRepository.list(new LambdaQueryWrapper<ApplicationCrypto>()
                    .in(ApplicationCrypto::getAppId, appIds))
                    .stream()
                    .collect(Collectors.toMap(ApplicationCrypto::getAppId, Function.identity(), (first, second) -> first));
            Map<String, ApplicationSignature> applicationSignatureMap = applicationSignatureRepository.list(new LambdaQueryWrapper<ApplicationSignature>()
                    .in(ApplicationSignature::getAppId, appIds))
                    .stream()
                    .collect(Collectors.toMap(ApplicationSignature::getAppId, Function.identity(), (first, second) -> first));
            Map<String, List<EnvironmentVariable>> environmentVariableMap = environmentVariableRepository.list(new LambdaQueryWrapper<EnvironmentVariable>()
                    .in(EnvironmentVariable::getAppId, appIds))
                    .stream()
                    .collect(Collectors.groupingBy(EnvironmentVariable::getAppId));
            // 与 IpAccessRuleMapper.listByAppId 的 status = 1 过滤保持等价
            Map<String, List<IpAccessRule>> ipAccessRuleMap = ipAccessRuleRepository.list(new LambdaQueryWrapper<IpAccessRule>()
                    .in(IpAccessRule::getAppId, appIds)
                    .eq(IpAccessRule::getStatus, Boolean.TRUE))
                    .stream()
                    .collect(Collectors.groupingBy(IpAccessRule::getAppId));
            for (Application data : applicationList) {
                String appId = data.getAppId();
                ApplicationExportVO applicationExportVo = ApplicationConvert.INSTANCE.convertApplicationExportVo(data);
                ApplicationCrypto applicationCrypto = applicationCryptoMap.get(appId);
                ApplicationCryptoExportVO crypto = ApplicationCryptoConvert.INSTANCE.convertApplicationCryptoExportVo(applicationCrypto);
                applicationExportVo.setCrypto(crypto);
                ApplicationSignature applicationSignature = applicationSignatureMap.get(appId);
                ApplicationSignatureExportVO signature = ApplicationSignatureConvert.INSTANCE.convertApplicationSignatureExportVo(applicationSignature);
                if (signature != null) {
                    signature.setAppSecret(ApplicationSignatureSecretMasker.mask(signature.getAppSecret()));
                }
                applicationExportVo.setSignature(signature);
                List<EnvironmentVariable> environmentVariableList = environmentVariableMap.getOrDefault(appId, List.of());
                List<EnvironmentVariableExportVO> environmentVariableExportList = EnvironmentVariableConvert.INSTANCE.convertEnvironmentVariableExportVoList(environmentVariableList);
                applicationExportVo.setEnvironmentVariableList(environmentVariableExportList);
                List<IpAccessRule> ipAccessRuleList = ipAccessRuleMap.getOrDefault(appId, List.of());
                List<IpAccessRuleExportVO> ipAccessRuleExportList = IpAccessRuleConvert.INSTANCE.convertIpAccessRuleExportVoList(ipAccessRuleList);
                applicationExportVo.setIpAccessRuleList(ipAccessRuleExportList);
                applicationExportVoList.add(applicationExportVo);
            }
        }
        JsonExportResponseWriter.writeJsonAttachment(response, "application_export_config", applicationExportVoList);
    }

    @Override
    public boolean refreshCache(ApplicationDTO applicationDto) {
        List<Application> applicationList = applicationRepository.list();
        if (CollectionUtils.isEmpty(applicationList)) {
            return Boolean.TRUE;
        }
        String tenantId = RequestLocalContextHolder.getTenantId();
        for (Application data : applicationList) {
            String appId = data.getAppId();
            applicationRepository.clearApplicationCache(tenantId, appId);
            environmentVariableRepository.clearEnvironmentVariableCache(appId);
            ipAccessRuleRepository.clearIpAccessRuleCache(appId);
            applicationRepository.getByAppId(appId);
            applicationRepository.getApplicationDataByAppId(appId);
            environmentVariableRepository.listByAppId(appId);
            ipAccessRuleRepository.listByAppId(appId);
        }
        return Boolean.TRUE;
    }
}
