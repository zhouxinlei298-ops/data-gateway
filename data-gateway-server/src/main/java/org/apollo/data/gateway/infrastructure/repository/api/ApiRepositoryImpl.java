package org.apollo.data.gateway.infrastructure.repository.api;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.compress.utils.Lists;
import org.apollo.data.gateway.domain.constant.CacheKeyDefinition;
import org.apollo.data.gateway.domain.convert.api.ApiConvert;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.infrastructure.entity.api.*;
import org.apollo.data.gateway.infrastructure.entity.system.TenantAPI;
import org.apollo.data.gateway.infrastructure.mapper.ApiHeaderMapper;
import org.apollo.data.gateway.infrastructure.mapper.ApiMapper;
import org.apollo.data.gateway.infrastructure.mapper.ApiRequestFieldMapper;
import org.apollo.data.gateway.infrastructure.mapper.ApiResponseFieldMapper;
import org.phoenix.cache.service.GeneralCacheService;
import org.phoenix.core.context.RequestLocalContextHolder;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * API接口定义 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class ApiRepositoryImpl extends ServiceImpl<ApiMapper, Api> implements ApiRepository {

    @Autowired
    private ApiHeaderMapper apiHeaderMapper;
    @Autowired
    private ApiRequestFieldMapper apiRequestFieldMapper;
    @Autowired
    private ApiResponseFieldMapper apiResponseFieldMapper;
    @Autowired
    private GeneralCacheService generalCacheService;

    @Override
    public ApiData getApiDataByModelCode(String appId, String modelCode) {
        String apiDataCacheId = StrUtil.format(CacheKeyDefinition.API_DATA, RequestLocalContextHolder.getTenant(), appId, modelCode);
        Function<String, ApiData> loader = k -> {
            Api api = getApiByModelCode(appId, modelCode);
            ArgumentAssert.notNull(api, "API接口定义不存在");
            ApiData apiData = ApiConvert.INSTANCE.convertApiData(api);
            List<ApiHeader> apiHeaders = apiHeaderMapper.selectList(new LambdaQueryWrapper<ApiHeader>()
                    .eq(ApiHeader::getApiId, api.getId()));
            apiData.setHeaders(apiHeaders);
            List<ApiRequestField> requestFields = apiRequestFieldMapper.selectList(new LambdaQueryWrapper<ApiRequestField>()
                    .eq(ApiRequestField::getApiId, api.getId()));
            apiData.setRequestFields(requestFields);
            List<ApiResponseField> responseFields = apiResponseFieldMapper.selectList(new LambdaQueryWrapper<ApiResponseField>()
                    .eq(ApiResponseField::getApiId, api.getId()));
            apiData.setResponseFields(responseFields);
            return apiData;
        };
        return generalCacheService.get(apiDataCacheId, loader, Duration.ofDays(2));


    }


    @Override
    public List<ApiData> getApiDataList(Api api) {
        List<Api> apiList = baseMapper.selectList(new QueryWrapper<>(api));
        if (CollectionUtils.isEmpty(apiList)) {
            return Lists.newArrayList();
        }
        List<ApiData> apiDataList = ApiConvert.INSTANCE.convertApiDataList(apiList);
        List<Long> apiIdList = apiList.stream().map(Api::getId).collect(Collectors.toList());
        List<ApiHeader> apiHeaders = apiHeaderMapper.selectList(new LambdaQueryWrapper<ApiHeader>()
                .in(ApiHeader::getApiId, apiIdList));
        Map<Long, List<ApiHeader>> apiHeaderMap = apiHeaders.stream().collect(Collectors.groupingBy(ApiHeader::getApiId));
        List<ApiRequestField> requestFields = apiRequestFieldMapper.selectList(new LambdaQueryWrapper<ApiRequestField>()
                .in(ApiRequestField::getApiId, apiIdList));
        Map<Long, List<ApiRequestField>> requestFieldMap = requestFields.stream().collect(Collectors.groupingBy(ApiRequestField::getApiId));
        List<ApiResponseField> responseFields = apiResponseFieldMapper.selectList(new LambdaQueryWrapper<ApiResponseField>()
                .in(ApiResponseField::getApiId, apiIdList));
        Map<Long, List<ApiResponseField>> responseFieldMap = responseFields.stream().collect(Collectors.groupingBy(ApiResponseField::getApiId));
        apiDataList.forEach(apiData -> {
            Long apiId = apiData.getId();
            List<ApiHeader> apiHeaderList = apiHeaderMap.getOrDefault(apiId, null);
            apiData.setHeaders(apiHeaderList);
            List<ApiRequestField> requestFieldList = requestFieldMap.getOrDefault(apiId, null);
            apiData.setRequestFields(requestFieldList);
            List<ApiResponseField> responseFieldList = responseFieldMap.getOrDefault(apiId, null);
            apiData.setResponseFields(responseFieldList);
        });
        return apiDataList;
    }

    @Override
    public Api getApiByModelCode(String appId, String modelCode) {
        return baseMapper.selectOne(new LambdaQueryWrapper<Api>().eq(Api::getAppId, appId)
                .eq(Api::getModelCode, modelCode).last("limit 1"));
    }

    @Override
    public Long countApiByModelCode(String appId, String modelCode) {
        return baseMapper.selectCount(new LambdaQueryWrapper<Api>().eq(Api::getAppId, appId)
                .eq(Api::getModelCode, modelCode));
    }

    @Override
    public List<TenantAPI> listByTenantIdList(List<String> tenantIdList) {
        return baseMapper.listByTenantIdList(tenantIdList);
    }

    @Override
    public void clearApiDataCache(Long apiId) {
        Api api = getById(apiId);
        ArgumentAssert.notNull(api, "API接口定义不存在");
        String appId = api.getAppId();
        String modelCode = api.getModelCode();
        String apiDataCacheId = StrUtil.format(CacheKeyDefinition.API_DATA, RequestLocalContextHolder.getTenant(), appId, modelCode);
        if (generalCacheService.exists(apiDataCacheId)) {
            generalCacheService.del(apiDataCacheId);
        }
    }
}
