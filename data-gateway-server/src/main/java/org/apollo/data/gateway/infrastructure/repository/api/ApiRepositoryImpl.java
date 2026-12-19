package org.apollo.data.gateway.infrastructure.repository.api;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.sparkzxl.cache.service.CacheService;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.compress.utils.Lists;
import org.apollo.data.gateway.domain.convert.api.ApiConvert;
import org.apollo.data.gateway.domain.convert.api.ApiHeaderConvert;
import org.apollo.data.gateway.domain.convert.api.ApiRequestFieldConvert;
import org.apollo.data.gateway.domain.convert.api.ApiResponseFieldConvert;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.api.ApiHeader;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
import org.apollo.data.gateway.infrastructure.entity.system.TenantAPI;
import org.apollo.data.gateway.infrastructure.framework.cache.HotspotCacheTtl;
import org.apollo.data.gateway.infrastructure.mapper.ApiHeaderMapper;
import org.apollo.data.gateway.infrastructure.mapper.ApiMapper;
import org.apollo.data.gateway.infrastructure.mapper.ApiRequestFieldMapper;
import org.apollo.data.gateway.infrastructure.mapper.ApiResponseFieldMapper;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.apollo.gateway.common.entity.ApiData;
import org.apollo.gateway.common.entity.HeaderData;
import org.apollo.gateway.common.entity.RequestFieldData;
import org.apollo.gateway.common.entity.ResponseFieldData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Collections;

import java.util.List;
import java.util.Map;
import java.util.Set;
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
    private CacheService cacheService;
    @Autowired
    private HotspotCacheTtl hotspotCacheTtl;

    @Override
    public ApiData getApiDataByModelCode(String appId, String modelCode) {
        String apiDataCacheId = StrUtil.format(CacheKeyDefinition.API_DATA, RequestLocalContextHolder.getTenantId(), appId, modelCode);
        Function<String, ApiData> loader = k -> {
            Api api = getApiByModelCode(appId, modelCode);
            ArgumentAssert.notNull(api, "API接口定义不存在");
            ApiData apiData = ApiConvert.INSTANCE.convertApiData(api);
            List<ApiHeader> apiHeaders = apiHeaderMapper.selectList(new LambdaQueryWrapper<ApiHeader>()
                    .eq(ApiHeader::getApiId, api.getId()));
            List<HeaderData> headers = ApiHeaderConvert.INSTANCE.convertHeaderDataList(apiHeaders);
            apiData.setHeaders(headers);
            List<ApiRequestField> apiRequestFields = apiRequestFieldMapper.selectList(new LambdaQueryWrapper<ApiRequestField>()
                    .eq(ApiRequestField::getApiId, api.getId()));
            List<RequestFieldData> requestFields = ApiRequestFieldConvert.INSTANCE.convertRequestFieldDataList(apiRequestFields);
            apiData.setRequestFields(requestFields);
            List<ApiResponseField> apiResponseFields = apiResponseFieldMapper.selectList(new LambdaQueryWrapper<ApiResponseField>()
                    .eq(ApiResponseField::getApiId, api.getId()));
            List<ResponseFieldData> responseFields = ApiResponseFieldConvert.INSTANCE.convertResponseFieldDataList(apiResponseFields);
            apiData.setResponseFields(responseFields);
            return apiData;
        };
        // 性能优化 T4：热点 key 回填追加 7d±2h TTL 兜底（del 为主、TTL 保底）
        return hotspotCacheTtl.get(cacheService, apiDataCacheId, loader);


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
            List<HeaderData> headerDataList = ApiHeaderConvert.INSTANCE.convertHeaderDataList(apiHeaderList);
            apiData.setHeaders(headerDataList);
            List<ApiRequestField> requestFieldList = requestFieldMap.getOrDefault(apiId, null);
            List<RequestFieldData> requestFieldDataList = ApiRequestFieldConvert.INSTANCE.convertRequestFieldDataList(requestFieldList);
            apiData.setRequestFields(requestFieldDataList);
            List<ApiResponseField> responseFieldList = responseFieldMap.getOrDefault(apiId, null);
            List<ResponseFieldData> responseFieldDataList = ApiResponseFieldConvert.INSTANCE.convertResponseFieldDataList(responseFieldList);
            apiData.setResponseFields(responseFieldDataList);
        });
        return apiDataList;
    }

    @Override
    public Api getApiByModelCode(String appId, String modelCode) {
        String tenantId = RequestLocalContextHolder.getTenantId();
        String apiCacheId = StrUtil.format(CacheKeyDefinition.API, tenantId, appId, modelCode);
        Function<String, Api> loader = k -> baseMapper.selectOne(new LambdaQueryWrapper<Api>().eq(Api::getAppId, appId)
                .eq(Api::getModelCode, modelCode).last("limit 1"));
        return hotspotCacheTtl.get(cacheService, apiCacheId, loader);
    }

    @Override
    public List<Api> listByAppIdAndModelCodeIn(Collection<String> appIdList, Collection<String> modelCodeList) {
        if (CollectionUtils.isEmpty(appIdList) || CollectionUtils.isEmpty(modelCodeList)) {
            return Collections.emptyList();
        }
        return list(new LambdaQueryWrapper<Api>()
                .in(Api::getAppId, appIdList)
                .in(Api::getModelCode, modelCodeList));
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
        String apiDataCacheId = StrUtil.format(CacheKeyDefinition.API_DATA, api.getTenantId(), appId, modelCode);
        if (cacheService.exists(apiDataCacheId)) {
            cacheService.del(apiDataCacheId);
        }
        // 清除API接口定义缓存
        clearApiByModelCodeCache(appId, modelCode);
    }

    @Override
    public void clearApiDataCache(String tenantId, String appId, String modelCode) {
        // 直接按删除前快照键清理，不回查数据库；记录已删除时回查必为空，回查式清理会失效
        String apiDataCacheId = StrUtil.format(CacheKeyDefinition.API_DATA, tenantId, appId, modelCode);
        if (cacheService.exists(apiDataCacheId)) {
            cacheService.del(apiDataCacheId);
        }
        String apiCacheId = StrUtil.format(CacheKeyDefinition.API, tenantId, appId, modelCode);
        if (cacheService.exists(apiCacheId)) {
            cacheService.del(apiCacheId);
        }
    }

    @Override
    public void clearApiByModelCodeCache(String appId, String modelCode) {
        Api api = baseMapper.selectOne(new LambdaQueryWrapper<Api>().eq(Api::getAppId, appId)
                .eq(Api::getModelCode, modelCode).last("limit 1"));
        if (api != null) {
            String apiCacheId = StrUtil.format(CacheKeyDefinition.API, api.getTenantId(), appId, modelCode);
            if (cacheService.exists(apiCacheId)) {
                cacheService.del(apiCacheId);
            }
        }
    }

    @Override
    public void deleteByTenantId(String tenantId) {
        clearApiDataCacheByTenantId(tenantId);
        baseMapper.deleteByTenantId(tenantId);
    }

    @Override
    public void clearApiDataCacheByTenantId(String tenantId) {
        // 清除该租户的API数据缓存
        String apiDataCacheId = StrUtil.format(CacheKeyDefinition.API_DATA_TENANT, tenantId);
        Set<String> apiDataKeys = cacheService.keys(apiDataCacheId);
        if (CollectionUtils.isNotEmpty(apiDataKeys)) {
            apiDataKeys.forEach(cacheService::del);
        }
        // 清除该租户的API接口定义缓存
        String apiCacheId = StrUtil.format(CacheKeyDefinition.API_TENANT, tenantId);
        Set<String> apiKeys = cacheService.keys(apiCacheId);
        if (CollectionUtils.isNotEmpty(apiKeys)) {
            apiKeys.forEach(cacheService::del);
        }
    }
}
