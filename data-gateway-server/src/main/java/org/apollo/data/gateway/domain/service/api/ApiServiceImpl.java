package org.apollo.data.gateway.domain.service.api;

import cn.hutool.core.io.IoUtil;
import cn.hutool.core.util.IdUtil;
import com.alibaba.fastjson.JSONArray;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.lock.annotation.DistributedLock;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.compress.utils.FileNameUtils;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.apollo.data.gateway.application.service.api.ApiService;
import org.apollo.data.gateway.domain.convert.api.ApiConvert;
import org.apollo.data.gateway.domain.convert.api.ApiHeaderConvert;
import org.apollo.data.gateway.domain.convert.api.ApiRequestFieldConvert;
import org.apollo.data.gateway.domain.convert.api.ApiResponseFieldConvert;
import org.apollo.data.gateway.domain.model.dto.api.ApiDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiVO;
import org.apollo.data.gateway.domain.repository.api.ApiHeaderRepository;
import org.apollo.data.gateway.domain.service.mapping.SchemaRuleBindingService;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRequestFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ApiResponseFieldRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.api.ModelRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTaskNodeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTriggerRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.api.ApiHeader;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;
import org.apollo.data.gateway.infrastructure.framework.enums.ApiRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.ImportModeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.ApiTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockFailureStrategy;
import org.apollo.data.gateway.infrastructure.framework.web.JsonExportResponseWriter;
import org.apollo.gateway.common.entity.ApiData;
import org.apollo.gateway.common.entity.HeaderData;
import org.apollo.gateway.common.entity.RequestFieldData;
import org.apollo.gateway.common.entity.ResponseFieldData;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Set;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * <p>
 * API接口定义 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApiServiceImpl implements ApiService {



    private static final long MAX_IMPORT_FILE_SIZE = 10L * 1024L * 1024L;

    private static final int MAX_IMPORT_API_COUNT = 1_000;

    private static final int MAX_IMPORT_CHILD_COUNT = 5_000;

    private final ApiRepository apiRepository;
    private final ApiHeaderRepository apiHeaderRepository;
    private final ApiRequestFieldRepository apiRequestFieldRepository;
    private final ApiResponseFieldRepository apiResponseFieldRepository;
    private final ApplicationRepository applicationRepository;
    private final TransformTaskRepository transformTaskRepository;
    private final ModelScopeRefreshService modelScopeRefreshService;
    private final ModelRepository modelRepository;
    private final WorkflowTaskNodeRepository workflowTaskNodeRepository;
    private final WorkflowTriggerRepository workflowTriggerRepository;
    private final SchemaRuleBindingService schemaRuleBindingService;
    /**
     * 分页条件查询
     *
     * @param apiDto: API接口定义DTO对象
     * @param page:   分页入参
     * @return Page<ApiVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<ApiVO> page(Page<Api> page, ApiDTO apiDto) {
        queryPageCheck(apiDto);
        Api api = convertPageQueryApi(apiDto);
        QueryWrapper<Api> queryWrapper = new QueryWrapper<>();
        queryWrapper.lambda().like(StringUtils.isNotBlank(apiDto.getApiName()), Api::getApiName, apiDto.getApiName());
        queryWrapper.lambda().eq(StringUtils.isNotBlank(apiDto.getModelCode()), Api::getModelCode, apiDto.getModelCode());
        queryWrapper.lambda().eq(StringUtils.isNotBlank(apiDto.getAppId()), Api::getAppId, apiDto.getAppId());
        queryWrapper.lambda().eq(StringUtils.isNotBlank(apiDto.getApiRole()), Api::getApiRole, apiDto.getApiRole());
        buildPageQueryWrapper(api, queryWrapper);
        Page<Api> apiPage = apiRepository.page(page, queryWrapper);
        Page<ApiVO> apiVoPage = convertApiVoPage(apiPage);
        schemaRuleBindingService.populateApiCodes(apiPage.getRecords(), apiVoPage.getRecords());
        return assignment(apiVoPage);
    }

    /**
     * 分页条件检查
     *
     * @param apiDto: API接口定义DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(ApiDTO apiDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param apiDto: API接口定义DTO对象
     * @return Api
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Api convertPageQueryApi(ApiDTO apiDto) {
        return ApiConvert.INSTANCE.convertApi(apiDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param api:          API接口定义
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(Api api, QueryWrapper<Api> queryWrapper) {
        queryWrapper.lambda()
                .orderByDesc(Api::getCreatedAt)
                .orderByAsc(Api::getModelCode);
    }

    /**
     * 分页,增强返回参数追加
     *
     * @param apiVOPage: 分页显示VO
     * @return Page<Api>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApiVO> assignment(Page<ApiVO> apiVOPage) {
        apiVOPage.getRecords().forEach(apiVO -> {
        });
        return apiVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<Api>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApiVO> convertApiVoPage(Page<Api> page) {
        return ApiConvert.INSTANCE.convertApiVoPage(page);
    }

    @Override
    public List<ApiVO> filterList(ApiDTO apiDto) {
        ArgumentAssert.notEmpty(apiDto.getAppId(), "应用ID不能为空");
        validateApiRole(apiDto.getApiRole());
        Api api = convertApiListQuery(apiDto);
        QueryWrapper<Api> queryWrapper = new QueryWrapper<>(api);
        buildListQueryWrapper(api, queryWrapper);
        List<Api> apiList = apiRepository.list(queryWrapper);
        List<ApiVO> apiVoList = convertApiVoList(apiList);
        schemaRuleBindingService.populateApiCodes(apiList, apiVoList);
        return assignment(apiVoList);
    }

    /**
     * 列表查询模型转换
     *
     * @param apiDto: API接口定义DTO对象
     * @return Page<Api>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Api convertApiListQuery(ApiDTO apiDto) {
        return ApiConvert.INSTANCE.convertApi(apiDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param api:          API接口定义
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(Api api, QueryWrapper<Api> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param apiList: API接口定义列表
     * @return List<ApiVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<ApiVO> convertApiVoList(List<Api> apiList) {
        return ApiConvert.INSTANCE.convertApiVoList(apiList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param apiVoList: API接口定义VO列表
     * @return List<Api>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private List<ApiVO> assignment(List<ApiVO> apiVoList) {
        apiVoList.forEach(apiVO -> {
        });
        return apiVoList;
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return ApiVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public ApiVO getById(Long id) {
        Api api = apiRepository.getById(id);
        ApiVO apiVo = convertApiVo(api);
        if (api != null) {
            schemaRuleBindingService.populateApiCodes(java.util.List.of(api), java.util.List.of(apiVo));
        }
        return assignment(apiVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param api: API接口定义
     * @return ApiVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiVO convertApiVo(Api api) {
        return ApiConvert.INSTANCE.convertApiVo(api);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param apiVO: API接口定义VO
     * @return Api
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiVO assignment(ApiVO apiVO) {
        return apiVO;
    }

    /**
     * 新增API接口定义
     *
     * @param apiSaveDto API接口定义新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @DistributedLock(
            name = "api-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).apiKey(T(com.github.sparkzxl.core.context.RequestLocalContextHolder).getTenantId())",
            expire = 30_000,
            acquireTimeout = 3_000,
            failureStrategy = ManagementLockFailureStrategy.class
    )
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(ApiSaveDTO apiSaveDto) {
        saveCheck(apiSaveDto);
        Api api = convertApiSaveModel(apiSaveDto);
        normalizeRoleOwnedFields(api);
        schemaRuleBindingService.bindApi(api, null, apiSaveDto.getRequestDataSchemaTemplateCode(),
                apiSaveDto.getResponseResultSchemaTemplateCode(), apiSaveDto.getResponseDataSchemaTemplateCode());
        boolean saved = apiRepository.save(api);
        if (saved) {
            modelScopeRefreshService.refreshModelScopeByApiId(api.getId());
        }
        return saved;
    }

    /**
     * 保存检查
     *
     * @param apiSaveDto: API接口定义保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(ApiSaveDTO apiSaveDto) {
        Application application = applicationRepository.getByAppId(apiSaveDto.getAppId());
        ArgumentAssert.notNull(application, "应用不存在");
        assertApplicationTenant(application);
        apiSaveDto.setAppType(application.getAppType());
        apiSaveDto.setAppName(application.getAppName());
        validateRpcType(apiSaveDto.getRpcType());
        validateApiType(apiSaveDto.getApiType());
        if (RpcTypeEnum.HTTP.getCode().equals(apiSaveDto.getRpcType())) {
            ArgumentAssert.notEmpty(apiSaveDto.getRequestMethod(), "HTTP方法不能为空");
        }
        validateApiRole(apiSaveDto.getApiRole());
        validateRoleEncryption(apiSaveDto.getApiRole(), apiSaveDto.getRequestIsEncrypted(), apiSaveDto.getResponseIsEncrypted());
        validateModelExists(application.getAppType(), apiSaveDto.getModelCode());
        long count = apiRepository.count(new LambdaQueryWrapper<Api>().eq(Api::getAppId, apiSaveDto.getAppId())
                .eq(Api::getModelCode, apiSaveDto.getModelCode()));
        ArgumentAssert.isTrue(count == 0, "每个应用目前仅支持配置一个数据模型接口");
    }

    /**
     * 新增模型转换
     *
     * @param apiSaveDto: API接口定义保存Dto
     * @return Api
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Api convertApiSaveModel(ApiSaveDTO apiSaveDto) {
        return ApiConvert.INSTANCE.convertApi(apiSaveDto);
    }

    /**
     * 修改API接口定义
     *
     * @param apiUpdateDto API接口定义修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @DistributedLock(
            name = "api-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).apiKey(T(com.github.sparkzxl.core.context.RequestLocalContextHolder).getTenantId())",
            expire = 30_000,
            acquireTimeout = 3_000,
            failureStrategy = ManagementLockFailureStrategy.class
    )
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(ApiUpdateDTO apiUpdateDto) {
        ArgumentAssert.notNull(apiUpdateDto.getId(), "id不能为空");
        Api originalApi = apiRepository.getById(apiUpdateDto.getId());
        ArgumentAssert.notNull(originalApi, "数据资源定义不存在");
        updateCheck(apiUpdateDto, originalApi);
        Api api = convertUpdateApiModel(apiUpdateDto);
        normalizeRoleOwnedFields(api);
        schemaRuleBindingService.bindApi(api, originalApi, apiUpdateDto.getRequestDataSchemaTemplateCode(),
                apiUpdateDto.getResponseResultSchemaTemplateCode(), apiUpdateDto.getResponseDataSchemaTemplateCode());
        LambdaUpdateWrapper<Api> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(api, lambdaUpdateWrapper);
        boolean updated = apiRepository.update(api, lambdaUpdateWrapper);
        if (updated) {
            modelScopeRefreshService.refreshModelScopeByApiId(api.getId());
            modelScopeRefreshService.pruneModelScope(
                    originalApi.getTenantId(),
                    originalApi.getAppType(),
                    originalApi.getModelCode());
            // 缓存失效延后到事务提交后执行，避免提交前并发读回填脏缓存
            registerApiCacheInvalidation(originalApi, api);
        }
        return updated;
    }

    /**
     * 更新检查
     *
     * @param apiUpdateDto: API接口定义更新对象
     * @param originalApi:  库中原API记录
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(ApiUpdateDTO apiUpdateDto, Api originalApi) {
        validateRpcType(apiUpdateDto.getRpcType());
        validateApiType(apiUpdateDto.getApiType());
        if (RpcTypeEnum.HTTP.getCode().equals(apiUpdateDto.getRpcType())) {
            ArgumentAssert.notEmpty(apiUpdateDto.getRequestMethod(), "HTTP方法不能为空");
        }
        validateApiRole(apiUpdateDto.getApiRole());
        validateRoleEncryption(apiUpdateDto.getApiRole(), apiUpdateDto.getRequestIsEncrypted(), apiUpdateDto.getResponseIsEncrypted());
        // 应用ID是数据面路由与模型范围的关联键，禁止修改（与租户ID不可变同一模式）
        ArgumentAssert.isTrue(Strings.CS.equals(originalApi.getAppId(), apiUpdateDto.getAppId()), "应用ID不允许修改");
        ArgumentAssert.isTrue(Strings.CS.equals(originalApi.getApiRole(), apiUpdateDto.getApiRole()), "资源用途角色不允许修改");
        if (isApiReferenced(originalApi)) {
            ArgumentAssert.isTrue(Strings.CS.equals(originalApi.getModelCode(), apiUpdateDto.getModelCode()), "API已被任务引用，不允许修改模型编码");
        }
        // 查重以库中生效的应用为准：appId不参与更新，按DTO传入值查重会与落库基准漂移
        long count = apiRepository.count(new LambdaQueryWrapper<Api>()
                .ne(Api::getId, originalApi.getId())
                .eq(Api::getAppId, originalApi.getAppId())
                .eq(Api::getModelCode, apiUpdateDto.getModelCode()));
        ArgumentAssert.isTrue(count == 0, "每个应用目前仅支持配置一个数据模型接口");
        validateModelExists(originalApi.getAppType(), apiUpdateDto.getModelCode());
    }

    /**
     * 构建修改条件
     *
     * @param api:           API接口定义
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(Api api, LambdaUpdateWrapper<Api> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(Api::getId, api.getId());
        if (ApiRoleEnum.SOURCE.getCode().equals(api.getApiRole())) {
            updateWrapper.set(Api::getResponseIsEncrypted, Boolean.FALSE)
                    .set(Api::getResponseResultSchema, null)
                    .set(Api::getResponseDataSchema, null)
                    .set(Api::getResponseExample, null);
        }
        if (ApiRoleEnum.TARGET.getCode().equals(api.getApiRole())) {
            updateWrapper.set(Api::getRequestIsEncrypted, Boolean.FALSE)
                    .set(Api::getRequestExample, null);
        }
    }

    /**
     * 修改模型转换
     *
     * @param apiUpdateDto: API接口定义更新对象
     * @return Api
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public Api convertUpdateApiModel(ApiUpdateDTO apiUpdateDto) {
        ArgumentAssert.notNull(apiUpdateDto.getId(), "id不能为空");
        Api api = ApiConvert.INSTANCE.convertApi(apiUpdateDto);
        api.setAppId(null);
        api.setAppType(null);
        api.setAppName(null);
        return api;
    }

    /**
     * 断言应用归属当前租户上下文，阻断跨租户引用通道。
     *
     * @param application 应用记录
     */
    private void assertApplicationTenant(Application application) {
        String currentTenantId = RequestLocalContextHolder.getTenantId();
        ArgumentAssert.notEmpty(currentTenantId, "租户上下文不能为空");
        ArgumentAssert.isTrue(Strings.CS.equals(application.getTenantId(), currentTenantId),
                "应用【{}】不属于当前租户", application.getAppId());
    }

    /**
     * 校验RPC类型枚举合法性。
     *
     * @param rpcType RPC类型编码
     */
    private void validateRpcType(String rpcType) {
        ArgumentAssert.notEmpty(rpcType, "RPC类型不能为空");
        ArgumentAssert.notNull(RpcTypeEnum.get(rpcType), "RPC类型非法");
    }

    /**
     * 校验API类型枚举合法性。
     *
     * @param apiType API类型编码
     */
    private void validateApiType(String apiType) {
        if (StringUtils.isNotEmpty(apiType)) {
            ArgumentAssert.notNull(ApiTypeEnum.get(apiType), "API类型非法");
        }
    }

    /**
     * 校验模型编码在指定应用类型下存在。
     *
     * @param appType   应用类型
     * @param modelCode 模型编码
     */
    private void validateModelExists(String appType, String modelCode) {
        ArgumentAssert.notNull(modelRepository.getByCode(appType, modelCode), "数据模型【{}】不存在", modelCode);
    }

    /**
     * 注册事务提交后的API数据缓存失效：改modelCode时按租户级兜底清理新旧键，失败仅记录日志。
     *
     * @param originalApi 更新前的原API记录
     * @param updatedApi  本次更新的API记录
     */
    private void registerApiCacheInvalidation(Api originalApi, Api updatedApi) {
        boolean modelCodeChanged = !Strings.CS.equals(originalApi.getModelCode(), updatedApi.getModelCode());
        Runnable cacheInvalidation = () -> {
            clearApiDataCacheQuietly(updatedApi.getId());
            if (modelCodeChanged) {
                try {
                    apiRepository.clearApiDataCacheByTenantId(originalApi.getTenantId());
                } catch (Exception ex) {
                    log.error("提交后按租户清理API数据缓存失败：tenantId={}", originalApi.getTenantId(), ex);
                }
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
     * 注册删除场景的API数据缓存失效：使用删除前快照按键清理，不回查数据库。
     *
     * @param snapshotApi 删除前的API记录快照
     */
    private void registerDeletedApiCacheInvalidation(Api snapshotApi) {
        Runnable cacheInvalidation = () -> {
            try {
                apiRepository.clearApiDataCache(snapshotApi.getTenantId(), snapshotApi.getAppId(), snapshotApi.getModelCode());
            } catch (Exception ex) {
                log.error("提交后按键清理API数据缓存失败：tenantId={}, appId={}, modelCode={}",
                        snapshotApi.getTenantId(), snapshotApi.getAppId(), snapshotApi.getModelCode(), ex);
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
     * 容错清理API数据缓存。
     *
     * @param apiId API主键
     */
    private void clearApiDataCacheQuietly(Long apiId) {
        try {
            apiRepository.clearApiDataCache(apiId);
        } catch (Exception ex) {
            log.error("提交后清理API数据缓存失败：apiId={}", apiId, ex);
        }
    }

    private void validateApiRole(String apiRole) {
        ArgumentAssert.notEmpty(apiRole, "资源用途角色不能为空");
        ArgumentAssert.notNull(ApiRoleEnum.get(apiRole), "接口用途角色非法");
    }

    private void validateRoleEncryption(String apiRole, Boolean requestIsEncrypted, Boolean responseIsEncrypted) {
        if (ApiRoleEnum.SOURCE.getCode().equals(apiRole)) {
            ArgumentAssert.notNull(requestIsEncrypted, "源请求加密标记不能为空");
            return;
        }
        if (ApiRoleEnum.TARGET.getCode().equals(apiRole)) {
            ArgumentAssert.notNull(responseIsEncrypted, "响应数据加密标记不能为空");
        }
    }

    private void normalizeRoleOwnedFields(Api api) {
        if (ApiRoleEnum.SOURCE.getCode().equals(api.getApiRole())) {
            api.setResponseIsEncrypted(Boolean.FALSE);
            api.setResponseResultSchema(null);
            api.setResponseDataSchema(null);
            api.setResponseExample(null);
            return;
        }
        if (ApiRoleEnum.TARGET.getCode().equals(api.getApiRole())) {
            api.setRequestIsEncrypted(Boolean.FALSE);
            api.setRequestExample(null);
        }
    }

    private boolean isApiReferenced(Api api) {
        long sourceCount = transformTaskRepository.count(new LambdaQueryWrapper<TransformTask>()
                .eq(TransformTask::getSourceAppId, api.getAppId())
                .eq(TransformTask::getSourceModelCode, api.getModelCode()));
        if (sourceCount > 0) {
            return true;
        }
        long targetCount = transformTaskRepository.count(new LambdaQueryWrapper<TransformTask>()
                .eq(TransformTask::getTargetAppId, api.getAppId())
                .eq(TransformTask::getTargetModelCode, api.getModelCode()));
        if (targetCount > 0) {
            return true;
        }
        // 工作流节点与触发器按模型编码全局路由（无appId维度），API改模型编码后工作流会静默停摆，一并纳入引用保护
        long nodeCount = workflowTaskNodeRepository.count(new LambdaQueryWrapper<WorkflowTaskNode>()
                .eq(WorkflowTaskNode::getSourceModelCode, api.getModelCode()));
        if (nodeCount > 0) {
            return true;
        }
        long triggerCount = workflowTriggerRepository.count(new LambdaQueryWrapper<WorkflowTrigger>()
                .eq(WorkflowTrigger::getStartModelCode, api.getModelCode()));
        return triggerCount > 0;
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
            name = "api-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).apiKey(T(com.github.sparkzxl.core.context.RequestLocalContextHolder).getTenantId())",
            expire = 30_000,
            acquireTimeout = 3_000,
            failureStrategy = ManagementLockFailureStrategy.class
    )
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        ArgumentAssert.notNull(id, "id不能为空");
        Api api = apiRepository.getById(id);
        ArgumentAssert.notNull(api, "数据资源定义不存在");
        // 被转换任务或工作流引用的API不允许删除：删除会静默停摆任务推送与工作流触发，须先解除引用
        ArgumentAssert.isTrue(!isApiReferenced(api),
                "API【{}/{}】已被转换任务或工作流引用，不允许删除，请先解除引用",
                api.getAppId(), api.getModelCode());
        boolean removed = apiRepository.removeById(id);
        if (removed) {
            // 删除后记录已不存在，须用删除前快照按键清理，回查式清理会因记录不存在而失败
            registerDeletedApiCacheInvalidation(api);
        }
        return removed;
    }

    /**
     * JSON API配置导入；导入方式为空时默认覆盖导入。
     *
     * @param multipartFile JSON配置文件
     * @param importMode    FULL_COVER / UPDATE_COVER，为空时默认 UPDATE_COVER
     * @return Boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @DistributedLock(
            name = "api-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).apiKey(T(com.github.sparkzxl.core.context.RequestLocalContextHolder).getTenantId())",
            expire = 360_000,
            acquireTimeout = 3_000,
            failureStrategy = ManagementLockFailureStrategy.class
    )
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public Boolean importExcel(MultipartFile multipartFile, String importMode) throws IOException {
        String tenantId = RequestLocalContextHolder.getTenantId();
        ArgumentAssert.notEmpty(tenantId, "租户上下文不能为空");
        String normalizedImportMode = ObjectUtils.isEmpty(importMode) ? ImportModeEnum.UPDATE_COVER.getCode() : importMode;
        ArgumentAssert.isTrue(ImportModeEnum.FULL_COVER.getCode().equals(normalizedImportMode)
                || ImportModeEnum.UPDATE_COVER.getCode().equals(normalizedImportMode), "导入方式不正确");
        return doImportExcel(multipartFile, normalizedImportMode);
    }

    private Boolean doImportExcel(MultipartFile multipartFile, String importMode) throws IOException {
        boolean fullImport = ImportModeEnum.FULL_COVER.getCode().equals(importMode);
        ImportedApiData importedData = buildImportedApiData(multipartFile, fullImport);
        if (fullImport) {
            // 旧 API 物理删除 + 导入用新雪花 ID，子表必须先清，避免孤儿数据
            apiHeaderRepository.deleteByTenantId(importedData.tenantId());
            apiRequestFieldRepository.deleteByTenantId(importedData.tenantId());
            apiResponseFieldRepository.deleteByTenantId(importedData.tenantId());
            apiRepository.deleteByTenantId(importedData.tenantId());
        } else {
            clearMatchedApiChildData(importedData.apiList());
        }
        saveImportedApiData(importedData, fullImport);
        registerImportedCacheInvalidation(importedData.apiList(), fullImport, importedData.tenantId());
        return Boolean.TRUE;
    }

    private ImportedApiData buildImportedApiData(MultipartFile multipartFile, boolean fullImport) throws IOException {
        validateImportFile(multipartFile);
        String apiJson = IoUtil.read(multipartFile.getInputStream(), StandardCharsets.UTF_8);
        List<ApiData> apiDataList = JSONArray.parseArray(apiJson, ApiData.class);
        ArgumentAssert.notEmpty(apiDataList, "导入数据不能为空");
        ArgumentAssert.isTrue(apiDataList.size() <= MAX_IMPORT_API_COUNT,
                "导入接口数量不能超过" + MAX_IMPORT_API_COUNT + "条");
        validateUniqueImportedApis(apiDataList);
        List<Api> finalApiList = Lists.newArrayList();
        List<ApiHeader> finalApiHeaderList = Lists.newArrayList();
        List<ApiRequestField> finalRequestFieldList = Lists.newArrayList();
        List<ApiResponseField> finalResponseFieldList = Lists.newArrayList();
        String tenantId = RequestLocalContextHolder.getTenantId();
        ArgumentAssert.notEmpty(tenantId, "租户上下文不能为空");
        List<String> appTypeList = apiDataList.stream()
                .map(ApiData::getAppType)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        List<Application> applicationList = applicationRepository.listByAppTypeList(appTypeList);
        Map<String, Application> applicationMap = applicationList.stream().collect(Collectors.toMap(
                Application::getAppType,
                Function.identity(),
                (left, right) -> {
                    throw new IllegalArgumentException("应用类型存在重复配置：" + left.getAppType());
                }));
        Map<String, List<Api>> existingApiMap = fullImport ? Map.of() : loadExistingApiMap(apiDataList, applicationMap);
        Map<Long, Map<String, ApiHeader>> existingHeaderMap =
                fullImport ? Map.of() : loadExistingHeaderMap(existingApiMap);
        Map<Long, Map<String, ApiRequestField>> existingRequestFieldMap =
                fullImport ? Map.of() : loadExistingRequestFieldMap(existingApiMap);
        Map<Long, Map<String, ApiResponseField>> existingResponseFieldMap =
                fullImport ? Map.of() : loadExistingResponseFieldMap(existingApiMap);
        String importUser = currentImportUser();
        for (int index = 0; index < apiDataList.size(); index++) {
            ApiData apiData = apiDataList.get(index);
            String apiLabel = importedApiLabel(index, apiData);
            validateImportedApiHeader(apiData, apiLabel);
            Application application = applicationMap.get(apiData.getAppType());
            ArgumentAssert.notNull(application, apiLabel + "应用不存在");
            long apiId = IdUtil.getSnowflakeNextId();
            Api api = new Api();
            api.setId(apiId);
            String apiBusinessKey = apiBusinessKey(application.getAppId(), apiData.getModelCode());
            List<Api> matchedApiList = existingApiMap.get(apiBusinessKey);
            if (CollectionUtils.isNotEmpty(matchedApiList)) {
                ArgumentAssert.isTrue(matchedApiList.size() == 1, apiLabel + "每个应用目前仅支持配置一个数据模型接口");
                Api matchedApi = matchedApiList.get(0);
                ArgumentAssert.isTrue(Strings.CS.equals(matchedApi.getApiRole(), apiData.getApiRole()),
                        apiLabel + "资源用途角色不允许修改");
                apiId = matchedApi.getId();
                api.setId(apiId);
            }
            api.setTenantId(tenantId);
            api.setAppId(application.getAppId());
            api.setAppType(application.getAppType());
            api.setAppName(application.getAppName());
            api.setModelCode(apiData.getModelCode());
            api.setApiName(apiData.getApiName());
            api.setApiPath(apiData.getApiPath());
            api.setApiType(apiData.getApiType());
            validateApiRole(apiData.getApiRole());
            validateRoleEncryption(apiData.getApiRole(), apiData.getRequestIsEncrypted(), apiData.getResponseIsEncrypted());
            api.setApiRole(apiData.getApiRole());
            api.setRequestIsEncrypted(apiData.getRequestIsEncrypted());
            api.setResponseIsEncrypted(apiData.getResponseIsEncrypted());
            api.setRpcType(apiData.getRpcType());
            api.setRequestMethod(apiData.getRequestMethod());
            api.setRequestFormat(apiData.getRequestFormat());
            api.setRequestDataSchema(apiData.getRequestDataSchema());
            api.setResponseResultSchema(apiData.getResponseResultSchema());
            api.setResponseDataSchema(apiData.getResponseDataSchema());
            api.setAuthType(apiData.getAuthType());
            api.setRateLimit(apiData.getRateLimit());
            api.setRequestExample(apiData.getRequestExample());
            api.setResponseExample(apiData.getResponseExample());
            api.setStatus(apiData.getStatus());
            ArgumentAssert.notNull(api.getStatus(), apiLabel + "资源状态不能为空");
            api.setDescription(apiData.getDescription());
            normalizeRoleOwnedFields(api);
            schemaRuleBindingService.importApi(api, apiLabel);
            api.setCreatedBy(importUser);
            api.setUpdatedBy(importUser);
            finalApiList.add(api);

            List<HeaderData> headerDataList = validateImportedChildList(
                    apiData.getHeaders(), apiLabel + "请求头", MAX_IMPORT_CHILD_COUNT);
            List<ApiHeader> apiHeaders = ApiHeaderConvert.INSTANCE.convertApiHeaderList(headerDataList);
            if (CollectionUtils.isNotEmpty(apiHeaders)) {
                validateUniqueHeaderKeys(apiHeaders, apiLabel);
                for (ApiHeader apiHeader : apiHeaders) {
                    ApiHeader existingHeader = existingHeaderMap.getOrDefault(apiId, Map.of())
                            .get(apiHeader.getHeaderKey());
                    apiHeader.setId(existingHeader == null ? IdUtil.getSnowflakeNextId() : existingHeader.getId());
                    apiHeader.setTenantId(tenantId);
                    apiHeader.setApiId(apiId);
                    apiHeader.setCreatedBy(importUser);
                    apiHeader.setCreatedAt(null);
                    apiHeader.setUpdatedBy(importUser);
                    apiHeader.setUpdatedAt(null);
                    finalApiHeaderList.add(apiHeader);
                }
            }

            List<RequestFieldData> requestFieldList = validateImportedChildList(
                    apiData.getRequestFields(), apiLabel + "请求字段", MAX_IMPORT_CHILD_COUNT);
            List<ApiRequestField> requestFields = ApiRequestFieldConvert.INSTANCE.convertApiRequestFieldList(requestFieldList);
            if (CollectionUtils.isNotEmpty(requestFields)) {
                validateUniqueRequestFieldPaths(requestFields, apiLabel);
                for (ApiRequestField requestField : requestFields) {
                    ApiRequestField existingField = existingRequestFieldMap.getOrDefault(apiId, Map.of())
                            .get(requestField.getFieldPath());
                    requestField.setId(existingField == null ? IdUtil.getSnowflakeNextId() : existingField.getId());
                    requestField.setTenantId(tenantId);
                    requestField.setApiId(apiId);
                    requestField.setCreatedBy(importUser);
                    requestField.setCreatedAt(null);
                    requestField.setUpdatedBy(importUser);
                    requestField.setUpdatedAt(null);
                    finalRequestFieldList.add(requestField);
                }
            }

            List<ResponseFieldData> responseFieldDataList = validateImportedChildList(
                    apiData.getResponseFields(), apiLabel + "响应字段", MAX_IMPORT_CHILD_COUNT);
            List<ApiResponseField> responseFields = ApiResponseFieldConvert.INSTANCE.convertApiResponseFieldList(responseFieldDataList);
            if (CollectionUtils.isNotEmpty(responseFields)) {
                validateUniqueResponseFieldPaths(responseFields, apiLabel);
                for (ApiResponseField responseField : responseFields) {
                    ApiResponseField existingField = existingResponseFieldMap.getOrDefault(apiId, Map.of())
                            .get(responseField.getFieldPath());
                    responseField.setId(existingField == null ? IdUtil.getSnowflakeNextId() : existingField.getId());
                    responseField.setTenantId(tenantId);
                    responseField.setApiId(apiId);
                    responseField.setCreatedBy(importUser);
                    responseField.setCreatedAt(null);
                    responseField.setUpdatedBy(importUser);
                    responseField.setUpdatedAt(null);
                    finalResponseFieldList.add(responseField);
                }
            }
        }
        return new ImportedApiData(
                tenantId, finalApiList, finalApiHeaderList, finalRequestFieldList, finalResponseFieldList);
    }

    private void saveImportedApiData(ImportedApiData importedData, boolean fullImport) {
        if (CollectionUtils.isNotEmpty(importedData.apiList())) {
            if (fullImport) {
                apiRepository.saveBatch(importedData.apiList());
            } else {
                apiRepository.saveOrUpdateBatch(importedData.apiList());
            }
        }
        if (CollectionUtils.isNotEmpty(importedData.headerList())) {
            if (fullImport) {
                apiHeaderRepository.saveBatch(importedData.headerList());
            } else {
                apiHeaderRepository.saveOrUpdateBatch(importedData.headerList());
            }
        }
        if (CollectionUtils.isNotEmpty(importedData.requestFieldList())) {
            if (fullImport) {
                apiRequestFieldRepository.saveBatch(importedData.requestFieldList());
            } else {
                apiRequestFieldRepository.saveOrUpdateBatch(importedData.requestFieldList());
            }
        }
        if (CollectionUtils.isNotEmpty(importedData.responseFieldList())) {
            if (fullImport) {
                apiResponseFieldRepository.saveBatch(importedData.responseFieldList());
            } else {
                apiResponseFieldRepository.saveOrUpdateBatch(importedData.responseFieldList());
            }
        }
    }

    private void clearMatchedApiChildData(List<Api> apiList) {
        if (CollectionUtils.isEmpty(apiList)) {
            return;
        }
        List<Long> apiIds = apiList.stream().map(Api::getId).filter(Objects::nonNull).toList();
        apiHeaderRepository.remove(new LambdaQueryWrapper<ApiHeader>().in(ApiHeader::getApiId, apiIds));
        apiRequestFieldRepository.remove(new LambdaQueryWrapper<ApiRequestField>().in(ApiRequestField::getApiId, apiIds));
        apiResponseFieldRepository.remove(new LambdaQueryWrapper<ApiResponseField>().in(ApiResponseField::getApiId, apiIds));
    }

    private void registerImportedCacheInvalidation(List<Api> importedApiList,
                                                   boolean fullImport,
                                                   String tenantId) {
        Runnable cacheInvalidation = () -> {
            if (fullImport) {
                apiRepository.clearApiDataCacheByTenantId(tenantId);
                return;
            }
            importedApiList.forEach(api -> {
                if (api.getId() != null) {
                    apiRepository.clearApiDataCache(api.getId());
                }
            });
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

    private void validateImportFile(MultipartFile multipartFile) {
        ArgumentAssert.notNull(multipartFile, "导入文件不能为空");
        ArgumentAssert.isTrue(!multipartFile.isEmpty(), "导入文件不能为空");
        ArgumentAssert.isTrue(multipartFile.getSize() <= MAX_IMPORT_FILE_SIZE, "导入文件大小不能超过10MB");
        String extension = FileNameUtils.getExtension(multipartFile.getOriginalFilename()).toLowerCase();
        ArgumentAssert.isTrue("json".equals(extension), "不是json文件,校验失败");
    }

    private void validateUniqueImportedApis(List<ApiData> apiDataList) {
        Set<String> apiKeys = new HashSet<>();
        for (int index = 0; index < apiDataList.size(); index++) {
            ApiData apiData = apiDataList.get(index);
            String apiKey = apiBusinessKey(apiData.getAppType(), apiData.getModelCode());
            if (!apiKeys.add(apiKey)) {
                throw new IllegalArgumentException(importedApiLabel(index, apiData) + "资源业务键重复");
            }
        }
    }

    private void validateImportedApiHeader(ApiData apiData, String apiLabel) {
        ArgumentAssert.notEmpty(apiData.getAppType(), apiLabel + "应用不能为空");
        ArgumentAssert.notEmpty(apiData.getModelCode(), apiLabel + "数据模型不能为空");
        ArgumentAssert.notEmpty(apiData.getApiName(), apiLabel + "资源名称不能为空");
        ArgumentAssert.notEmpty(apiData.getApiPath(), apiLabel + "接口路径不能为空");
        ArgumentAssert.notEmpty(apiData.getApiType(), apiLabel + "操作类型不能为空");
        ArgumentAssert.notEmpty(apiData.getRpcType(), apiLabel + "RPC类型不能为空");
        ArgumentAssert.notEmpty(apiData.getRequestFormat(), apiLabel + "请求格式不能为空");
        ArgumentAssert.notNull(apiData.getAuthType(), apiLabel + "认证类型不能为空");
        ArgumentAssert.notNull(apiData.getRateLimit(), apiLabel + "限流值不能为空");
        if (RpcTypeEnum.HTTP.getCode().equals(apiData.getRpcType())) {
            ArgumentAssert.notEmpty(apiData.getRequestMethod(), apiLabel + "HTTP方法不能为空");
        }
    }

    private <T> List<T> validateImportedChildList(List<T> childList, String childLabel, int maxCount) {
        if (CollectionUtils.isEmpty(childList)) {
            return Lists.newArrayList();
        }
        ArgumentAssert.isTrue(childList.size() <= maxCount,
                childLabel + "数量不能超过" + maxCount + "条");
        return childList;
    }

    private void validateUniqueHeaderKeys(List<ApiHeader> headerList, String apiLabel) {
        Set<String> headerKeys = new HashSet<>();
        for (ApiHeader header : headerList) {
            ArgumentAssert.notEmpty(header.getHeaderKey(), apiLabel + "请求头键名不能为空");
            if (!headerKeys.add(header.getHeaderKey())) {
                throw new IllegalArgumentException(apiLabel + "请求头键名重复：" + header.getHeaderKey());
            }
        }
    }

    private void validateUniqueRequestFieldPaths(List<ApiRequestField> requestFieldList, String apiLabel) {
        Set<String> fieldPaths = new HashSet<>();
        for (ApiRequestField requestField : requestFieldList) {
            ArgumentAssert.notEmpty(requestField.getFieldPath(), apiLabel + "资源入参字段路径不能为空");
            if (!fieldPaths.add(requestField.getFieldPath())) {
                throw new IllegalArgumentException(apiLabel + "资源入参字段路径重复：" + requestField.getFieldPath());
            }
        }
    }

    private void validateUniqueResponseFieldPaths(List<ApiResponseField> responseFieldList, String apiLabel) {
        Set<String> fieldPaths = new HashSet<>();
        for (ApiResponseField responseField : responseFieldList) {
            ArgumentAssert.notEmpty(responseField.getFieldPath(), apiLabel + "资源出参字段路径不能为空");
            if (!fieldPaths.add(responseField.getFieldPath())) {
                throw new IllegalArgumentException(apiLabel + "资源出参字段路径重复：" + responseField.getFieldPath());
            }
        }
    }

    private Map<String, List<Api>> loadExistingApiMap(List<ApiData> apiDataList,
                                                      Map<String, Application> applicationMap) {
        List<ApiData> resolvableApiDataList = apiDataList.stream()
                .filter(apiData -> applicationMap.containsKey(apiData.getAppType())
                        && StringUtils.isNotBlank(apiData.getModelCode()))
                .toList();
        if (CollectionUtils.isEmpty(resolvableApiDataList)) {
            return Map.of();
        }
        List<String> appIds = resolvableApiDataList.stream()
                .map(apiData -> applicationMap.get(apiData.getAppType()).getAppId())
                .filter(StringUtils::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
        List<String> modelCodes = resolvableApiDataList.stream()
                .map(ApiData::getModelCode)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(appIds) || CollectionUtils.isEmpty(modelCodes)) {
            return Map.of();
        }
        List<Api> apiList = apiRepository.list(new LambdaQueryWrapper<Api>()
                .in(Api::getAppId, appIds)
                .in(Api::getModelCode, modelCodes));
        return apiList.stream().collect(Collectors.groupingBy(
                api -> apiBusinessKey(api.getAppId(), api.getModelCode())));
    }

    private Map<Long, Map<String, ApiHeader>> loadExistingHeaderMap(Map<String, List<Api>> existingApiMap) {
        List<Long> apiIds = existingApiIds(existingApiMap);
        if (CollectionUtils.isEmpty(apiIds)) {
            return Map.of();
        }
        List<ApiHeader> headerList = apiHeaderRepository.list(new LambdaQueryWrapper<ApiHeader>()
                .in(ApiHeader::getApiId, apiIds));
        Map<Long, List<ApiHeader>> grouped = headerList.stream()
                .collect(Collectors.groupingBy(ApiHeader::getApiId));
        Map<Long, Map<String, ApiHeader>> result = new LinkedHashMap<>();
        grouped.forEach((apiId, headers) -> {
            Map<String, List<ApiHeader>> duplicateMap = headers.stream()
                    .filter(header -> StringUtils.isNotBlank(header.getHeaderKey()))
                    .collect(Collectors.groupingBy(ApiHeader::getHeaderKey));
            duplicateMap.forEach((headerKey, duplicatedHeaders) -> {
                if (duplicatedHeaders.size() > 1) {
                    throw new IllegalArgumentException("API请求头存在重复配置：apiId=" + apiId + ", headerKey=" + headerKey);
                }
            });
            result.put(apiId, duplicateMap.keySet().stream().collect(Collectors.toMap(
                    Function.identity(),
                    key -> duplicateMap.get(key).get(0),
                    (left, right) -> left,
                    LinkedHashMap::new)));
        });
        return result;
    }

    private Map<Long, Map<String, ApiRequestField>> loadExistingRequestFieldMap(Map<String, List<Api>> existingApiMap) {
        List<Long> apiIds = existingApiIds(existingApiMap);
        if (CollectionUtils.isEmpty(apiIds)) {
            return Map.of();
        }
        List<ApiRequestField> fieldList = apiRequestFieldRepository.list(new LambdaQueryWrapper<ApiRequestField>()
                .in(ApiRequestField::getApiId, apiIds));
        Map<Long, List<ApiRequestField>> grouped = fieldList.stream()
                .collect(Collectors.groupingBy(ApiRequestField::getApiId));
        Map<Long, Map<String, ApiRequestField>> result = new LinkedHashMap<>();
        grouped.forEach((apiId, fields) -> result.put(apiId,
                toUniqueFieldMap(fields, ApiRequestField::getFieldPath,
                        "API请求字段存在重复配置：apiId=" + apiId + ", fieldPath=")));
        return result;
    }

    private Map<Long, Map<String, ApiResponseField>> loadExistingResponseFieldMap(Map<String, List<Api>> existingApiMap) {
        List<Long> apiIds = existingApiIds(existingApiMap);
        if (CollectionUtils.isEmpty(apiIds)) {
            return Map.of();
        }
        List<ApiResponseField> fieldList = apiResponseFieldRepository.list(new LambdaQueryWrapper<ApiResponseField>()
                .in(ApiResponseField::getApiId, apiIds));
        Map<Long, List<ApiResponseField>> grouped = fieldList.stream()
                .collect(Collectors.groupingBy(ApiResponseField::getApiId));
        Map<Long, Map<String, ApiResponseField>> result = new LinkedHashMap<>();
        grouped.forEach((apiId, fields) -> result.put(apiId,
                toUniqueFieldMap(fields, ApiResponseField::getFieldPath,
                        "API响应字段存在重复配置：apiId=" + apiId + ", fieldPath=")));
        return result;
    }

    private List<Long> existingApiIds(Map<String, List<Api>> existingApiMap) {
        return existingApiMap.values().stream()
                .flatMap(List::stream)
                .map(Api::getId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    private <T> Map<String, T> toUniqueFieldMap(List<T> fieldList,
                                                Function<T, String> fieldPathGetter,
                                                String duplicateMessagePrefix) {
        Map<String, List<T>> grouped = fieldList.stream()
                .filter(field -> StringUtils.isNotBlank(fieldPathGetter.apply(field)))
                .collect(Collectors.groupingBy(fieldPathGetter));
        grouped.forEach((fieldPath, fields) -> {
            if (fields.size() > 1) {
                throw new IllegalArgumentException(duplicateMessagePrefix + fieldPath);
            }
        });
        return grouped.entrySet().stream().collect(Collectors.toMap(
                Map.Entry::getKey,
                entry -> entry.getValue().get(0),
                (left, right) -> left,
                LinkedHashMap::new));
    }

    private String apiBusinessKey(String appId, String modelCode) {
        return Stream.of(appId, modelCode)
                .map(value -> value == null ? "" : value)
                .collect(Collectors.joining("|"));
    }

    private String importedApiLabel(int index, ApiData apiData) {
        return "第" + (index + 1) + "条接口[" + Objects.requireNonNullElse(apiData.getModelCode(), "") + "]";
    }

    private record ImportedApiData(String tenantId,
                                   List<Api> apiList,
                                   List<ApiHeader> headerList,
                                   List<ApiRequestField> requestFieldList,
                                   List<ApiResponseField> responseFieldList) {
    }

    private String currentImportUser() {
        String account = RequestLocalContextHolder.getAccount();
        if (StringUtils.isNotBlank(account)) {
            return account;
        }
        String name = RequestLocalContextHolder.getName();
        return StringUtils.isNotBlank(name) ? name : "system";
    }

    /**
     * Excel导出
     *
     * @param apiDto   API接口定义导出DTO
     * @param response http response
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @SneakyThrows(IOException.class)
    public void exportData(ApiDTO apiDto, HttpServletResponse response) {
        Api api = ApiConvert.INSTANCE.convertApi(apiDto);
        List<ApiData> apiDataList = apiRepository.getApiDataList(api);
        JsonExportResponseWriter.writeJsonAttachment(response, "api_data_export_config", apiDataList);
    }

    @Override
    public boolean refreshCache(ApiDTO apiDto) {
        List<Api> apiList = apiRepository.list();
        if (CollectionUtils.isEmpty(apiList)) {
            return Boolean.TRUE;
        }
        for (Api data : apiList) {
            apiRepository.clearApiDataCache(data.getId());
            apiRepository.getApiByModelCode(data.getAppId(), data.getModelCode());
            apiRepository.getApiDataByModelCode(data.getAppId(), data.getModelCode());
        }
        return Boolean.TRUE;
    }
}
