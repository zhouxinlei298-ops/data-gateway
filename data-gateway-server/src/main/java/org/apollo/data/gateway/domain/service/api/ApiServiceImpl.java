package org.apollo.data.gateway.domain.service.api;

import cn.hutool.core.io.IoUtil;
import cn.hutool.core.util.IdUtil;
import com.alibaba.fastjson.JSONArray;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.json.JsonUtils;
import com.github.sparkzxl.core.util.ArgumentAssert;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.compress.utils.FileNameUtils;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.StringUtils;
import org.apache.http.entity.ContentType;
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
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRequestFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ApiResponseFieldRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.api.ApiHeader;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.enums.ApiRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum;
import org.apollo.gateway.common.entity.ApiData;
import org.apollo.gateway.common.entity.HeaderData;
import org.apollo.gateway.common.entity.RequestFieldData;
import org.apollo.gateway.common.entity.ResponseFieldData;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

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

    private final ApiRepository apiRepository;
    private final ApiHeaderRepository apiHeaderRepository;
    private final ApiRequestFieldRepository apiRequestFieldRepository;
    private final ApiResponseFieldRepository apiResponseFieldRepository;
    private final ApplicationRepository applicationRepository;
    private final TransformTaskRepository transformTaskRepository;
    private final ModelScopeRefreshService modelScopeRefreshService;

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
        return assignment(convertApiVoPage(apiPage));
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

    /**
     * 集合条件查询
     *
     * @param apiDto: API接口定义DTO对象
     * @return List<ApiVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public List<ApiVO> list(ApiDTO apiDto) {
        queryListCheck(apiDto);
        Api api = convertApiListQuery(apiDto);
        QueryWrapper<Api> queryWrapper = new QueryWrapper<>(api);
        buildListQueryWrapper(api, queryWrapper);
        List<Api> apiList = apiRepository.list(queryWrapper);
        List<ApiVO> apiVoList = convertApiVoList(apiList);
        return assignment(apiVoList);
    }

    @Override
    public List<ApiVO> filterList(ApiDTO apiDto) {
        ArgumentAssert.notEmpty(apiDto.getAppId(), "应用ID不能为空");
        validateApiRole(apiDto.getApiRole());
        Api api = convertApiListQuery(apiDto);
        QueryWrapper<Api> queryWrapper = new QueryWrapper<>(api);
        buildListQueryWrapper(api, queryWrapper);
        List<Api> apiList = apiRepository.list(queryWrapper);
        return assignment(convertApiVoList(apiList));
    }

    /**
     * 集合条件检查
     *
     * @param apiDto: API接口定义DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(ApiDTO apiDto) {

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

    @Override
    public ApiVO getApiByModelCode(String appId, String modelCode) {
        Api api = apiRepository.getApiByModelCode(appId, modelCode);
        ApiVO apiVo = convertApiVo(api);
        return assignment(apiVo);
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
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(ApiSaveDTO apiSaveDto) {
        saveCheck(apiSaveDto);
        Api api = convertApiSaveModel(apiSaveDto);
        normalizeRoleOwnedFields(api);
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
        apiSaveDto.setAppType(application.getAppType());
        apiSaveDto.setAppName(application.getAppName());
        String rpcType = apiSaveDto.getRpcType();
        if (RpcTypeEnum.HTTP.getCode().equals(rpcType)) {
            ArgumentAssert.notEmpty(apiSaveDto.getRequestMethod(), "HTTP方法不能为空");
        }
        validateApiRole(apiSaveDto.getApiRole());
        validateRoleSchema(apiSaveDto.getApiRole(), apiSaveDto.getRequestDataSourceSchema(), apiSaveDto.getResponseResultRuleSchema());
        validateRoleEncryption(apiSaveDto.getApiRole(), apiSaveDto.getRequestIsEncrypted(), apiSaveDto.getResponseIsEncrypted());
        long count = apiRepository.count(new LambdaQueryWrapper<Api>().eq(Api::getAppId, apiSaveDto.getAppId())
                .eq(Api::getModelCode, apiSaveDto.getModelCode()));
        ArgumentAssert.isTrue(count == 0, "每个应用目前仅支持配置一个模型接口");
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
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(ApiUpdateDTO apiUpdateDto) {
        Api originalApi = apiRepository.getById(apiUpdateDto.getId());
        updateCheck(apiUpdateDto);
        Api api = convertUpdateApiModel(apiUpdateDto);
        normalizeRoleOwnedFields(api);
        LambdaUpdateWrapper<Api> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(api, lambdaUpdateWrapper);
        apiRepository.clearApiDataCache(api.getId());
        boolean updated = apiRepository.update(api, lambdaUpdateWrapper);
        if (updated) {
            modelScopeRefreshService.refreshModelScopeByApiId(api.getId());
            if (originalApi != null) {
                modelScopeRefreshService.pruneModelScope(
                        originalApi.getTenantId(),
                        originalApi.getAppType(),
                        originalApi.getModelCode());
            }
        }
        return updated;
    }

    /**
     * 更新检查
     *
     * @param apiUpdateDto: API接口定义更新对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(ApiUpdateDTO apiUpdateDto) {
        String rpcType = apiUpdateDto.getRpcType();
        if (RpcTypeEnum.HTTP.getCode().equals(rpcType)) {
            ArgumentAssert.notEmpty(apiUpdateDto.getRequestMethod(), "HTTP方法不能为空");
        }
        validateApiRole(apiUpdateDto.getApiRole());
        validateRoleSchema(apiUpdateDto.getApiRole(), apiUpdateDto.getRequestDataSourceSchema(), apiUpdateDto.getResponseResultRuleSchema());
        validateRoleEncryption(apiUpdateDto.getApiRole(), apiUpdateDto.getRequestIsEncrypted(), apiUpdateDto.getResponseIsEncrypted());
        Api originalApi = apiRepository.getById(apiUpdateDto.getId());
        ArgumentAssert.notNull(originalApi, "API接口定义不存在");
        ArgumentAssert.isTrue(StringUtils.equals(originalApi.getApiRole(), apiUpdateDto.getApiRole()), "接口用途角色不允许修改");
        if (isApiReferenced(originalApi)) {
            ArgumentAssert.isTrue(StringUtils.equals(originalApi.getModelCode(), apiUpdateDto.getModelCode()), "API已被任务引用，不允许修改模型编码");
        }
        long count = apiRepository.count(new LambdaQueryWrapper<Api>()
                .ne(Api::getId, apiUpdateDto.getId())
                .eq(Api::getAppId, apiUpdateDto.getAppId())
                .eq(Api::getModelCode, apiUpdateDto.getModelCode()));
        ArgumentAssert.isTrue(count == 0, "每个应用目前仅支持配置一个模型接口");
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
                    .set(Api::getResponseResultRuleSchema, null)
                    .set(Api::getResponseExample, null);
        }
        if (ApiRoleEnum.TARGET.getCode().equals(api.getApiRole())) {
            updateWrapper.set(Api::getRequestIsEncrypted, Boolean.FALSE)
                    .set(Api::getRequestDataSourceSchema, null)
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

    private void validateApiRole(String apiRole) {
        ArgumentAssert.notEmpty(apiRole, "接口用途角色不能为空");
        ArgumentAssert.notNull(ApiRoleEnum.get(apiRole), "接口用途角色非法");
    }

    private void validateRoleSchema(String apiRole, String requestDataSourceSchema, String responseResultRuleSchema) {
        if (ApiRoleEnum.SOURCE.getCode().equals(apiRole)) {
            ArgumentAssert.notEmpty(requestDataSourceSchema, "请求数据来源不能为空");
            return;
        }
        if (ApiRoleEnum.TARGET.getCode().equals(apiRole)) {
            ArgumentAssert.notEmpty(responseResultRuleSchema, "响应结果规则不能为空");
        }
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
            api.setResponseResultRuleSchema(null);
            api.setResponseExample(null);
            return;
        }
        if (ApiRoleEnum.TARGET.getCode().equals(api.getApiRole())) {
            api.setRequestIsEncrypted(Boolean.FALSE);
            api.setRequestDataSourceSchema(null);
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
        return targetCount > 0;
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
        apiRepository.clearApiDataCache(id);
        return apiRepository.removeById(id);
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
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public Boolean importExcel(MultipartFile multipartFile) throws IOException {
        String originalFilename = multipartFile.getOriginalFilename();
        String extension = FileNameUtils.getExtension(originalFilename);
        ArgumentAssert.isTrue("json".equals(extension), "不是json文件,校验失败");
        String apiJson = IoUtil.read(multipartFile.getInputStream(), StandardCharsets.UTF_8);
        List<ApiData> apiDataList = JSONArray.parseArray(apiJson, ApiData.class);
        List<ApiRequestField> finalRequestFieldList = Lists.newArrayList();
        List<Api> finalApiList = Lists.newArrayList();
        List<ApiHeader> finalApiHeaderList = Lists.newArrayList();
        List<ApiResponseField> finalResponseFieldList = Lists.newArrayList();
        String tenantId = RequestLocalContextHolder.getTenantId();
        List<String> appTypeList = apiDataList.stream().map(ApiData::getAppType).distinct().collect(Collectors.toList());
        List<Application> applicationList = applicationRepository.listByAppTypeList(appTypeList);
        Map<String, Application> applicationMap = applicationList.stream().collect(Collectors.toMap(Application::getAppType, Function.identity(), (k1, k2) -> k2));
        for (ApiData apiData : apiDataList) {
            long apiId = IdUtil.getSnowflakeNextId();
            Api api = new Api();
            api.setId(apiId);
            Application application = applicationMap.get(apiData.getAppType());
            ArgumentAssert.notNull(application, "应用不存在");
            api.setTenantId(tenantId);
            api.setAppId(application.getAppId());
            api.setAppType(application.getAppType());
            api.setAppName(application.getAppName());
            api.setModelCode(apiData.getModelCode());
            api.setApiName(apiData.getApiName());
            api.setApiPath(apiData.getApiPath());
            api.setApiType(apiData.getApiType());
            validateApiRole(apiData.getApiRole());
            validateRoleSchema(apiData.getApiRole(), apiData.getRequestDataSourceSchema(), apiData.getResponseResultRuleSchema());
            validateRoleEncryption(apiData.getApiRole(), apiData.getRequestIsEncrypted(), apiData.getResponseIsEncrypted());
            api.setApiRole(apiData.getApiRole());
            api.setRequestIsEncrypted(apiData.getRequestIsEncrypted());
            api.setResponseIsEncrypted(apiData.getResponseIsEncrypted());
            api.setRpcType(apiData.getRpcType());
            api.setRequestMethod(apiData.getRequestMethod());
            api.setRequestFormat(apiData.getRequestFormat());
            api.setRequestDataSourceSchema(apiData.getRequestDataSourceSchema());
            api.setResponseResultRuleSchema(apiData.getResponseResultRuleSchema());
            api.setAuthType(apiData.getAuthType());
            api.setRateLimit(apiData.getRateLimit());
            api.setRequestExample(apiData.getRequestExample());
            api.setResponseExample(apiData.getResponseExample());
            normalizeRoleOwnedFields(api);
            finalApiList.add(api);
            List<HeaderData> headerDataList = apiData.getHeaders();
            List<ApiHeader> apiHeaders = ApiHeaderConvert.INSTANCE.convertApiHeaderList(headerDataList);
            if (CollectionUtils.isNotEmpty(apiHeaders)) {
                for (ApiHeader apiHeader : apiHeaders) {
                    apiHeader.setId(null);
                    apiHeader.setTenantId(tenantId);
                    apiHeader.setApiId(apiId);
                    apiHeader.setCreatedBy("admin");
                    apiHeader.setCreatedAt(null);
                    apiHeader.setUpdatedBy("admin");
                    apiHeader.setUpdatedAt(null);
                    finalApiHeaderList.add(apiHeader);
                }
            }
            List<RequestFieldData> requestFieldList = apiData.getRequestFields();
            List<ApiRequestField> requestFields = ApiRequestFieldConvert.INSTANCE.convertApiRequestFieldList(requestFieldList);
            if (CollectionUtils.isNotEmpty(requestFields)) {
                for (ApiRequestField requestField : requestFields) {
                    requestField.setId(null);
                    requestField.setTenantId(tenantId);
                    requestField.setApiId(apiId);
                    requestField.setCreatedBy("admin");
                    requestField.setCreatedAt(null);
                    requestField.setUpdatedBy("admin");
                    requestField.setUpdatedAt(null);
                    finalRequestFieldList.add(requestField);
                }
            }
            List<ResponseFieldData> responseFieldDataList = apiData.getResponseFields();
            List<ApiResponseField> responseFields = ApiResponseFieldConvert.INSTANCE.convertApiResponseFieldList(responseFieldDataList);
            if (CollectionUtils.isNotEmpty(responseFields)) {
                for (ApiResponseField responseField : responseFields) {
                    responseField.setId(null);
                    responseField.setTenantId(tenantId);
                    responseField.setApiId(apiId);
                    responseField.setCreatedBy("admin");
                    responseField.setCreatedAt(null);
                    responseField.setUpdatedBy("admin");
                    responseField.setUpdatedAt(null);
                    finalResponseFieldList.add(responseField);
                }
            }
        }
        apiRepository.deleteByTenantId(tenantId);
        apiRequestFieldRepository.deleteByTenantId(tenantId);
        apiHeaderRepository.deleteByTenantId(tenantId);
        apiResponseFieldRepository.deleteByTenantId(tenantId);

        if (CollectionUtils.isNotEmpty(finalApiList)) {
            apiRepository.saveBatch(finalApiList);
        }
        if (CollectionUtils.isNotEmpty(finalRequestFieldList)) {
            apiRequestFieldRepository.saveBatch(finalRequestFieldList);
        }
        if (CollectionUtils.isNotEmpty(finalApiHeaderList)) {
            apiHeaderRepository.saveBatch(finalApiHeaderList);
        }
        if (CollectionUtils.isNotEmpty(finalResponseFieldList)) {
            apiResponseFieldRepository.saveBatch(finalResponseFieldList);
        }
        return Boolean.TRUE;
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
        String json = JsonUtils.getJson().toJsonPretty(apiDataList);
        InputStream inputStream = IoUtil.toUtf8Stream(json);
        ServletOutputStream outputStream = null;
        try {
            // 清空response
            response.reset();
            response.setContentType(ContentType.APPLICATION_OCTET_STREAM.getMimeType());
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            String filename = "api_data_export_config_".concat(System.currentTimeMillis() + ".json");
            response.setHeader("Content-disposition", "attachment;filename=" + URLEncoder.encode(filename, StandardCharsets.UTF_8));
            outputStream = response.getOutputStream();
            int length;
            byte[] bs = new byte[1024];
            while ((length = inputStream.read(bs)) != -1) {
                outputStream.write(bs, 0, length);
            }
        } catch (IOException e) {
            log.error("导出API数据JSON失败：{}", e.getMessage());
        } finally {
            if (Objects.nonNull(outputStream)) {
                outputStream.close();
            }
            if (Objects.nonNull(inputStream)) {
                inputStream.close();
            }
        }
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
