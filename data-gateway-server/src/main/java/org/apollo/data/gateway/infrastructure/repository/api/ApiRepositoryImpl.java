package org.apollo.data.gateway.infrastructure.repository.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.domain.convert.api.ApiConvert;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.infrastructure.entity.api.*;
import org.apollo.data.gateway.infrastructure.mapper.*;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;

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
    private ApiRequestSchemaMapper apiRequestSchemaMapper;
    @Autowired
    private ApiRequestFieldMapper apiRequestFieldMapper;
    @Autowired
    private ApiResponseSchemaMapper apiResponseSchemaMapper;
    @Autowired
    private ApiResponseFieldMapper apiResponseFieldMapper;

    @Override
    public ApiData getApiDataByModelCode(String appId, String modelCode) {
        Api api = baseMapper.selectOne(new LambdaQueryWrapper<Api>().eq(Api::getAppId, appId)
                .eq(Api::getModelCode, modelCode).last("limit 1"));
        ArgumentAssert.notNull(api, "API接口定义不存在");
        ApiData apiData = ApiConvert.INSTANCE.convertApiData(api);
        List<ApiHeader> apiHeaders = apiHeaderMapper.selectList(new LambdaQueryWrapper<ApiHeader>()
                .eq(ApiHeader::getApiId, api.getId()));
        apiData.setHeaders(apiHeaders);
        ApiRequestSchema apiRequestSchema = apiRequestSchemaMapper.selectOne(new LambdaQueryWrapper<ApiRequestSchema>()
                .eq(ApiRequestSchema::getApiId, api.getId()).last("limit 1"));
        apiData.setRequestSchema(apiRequestSchema);
        if (ObjectUtils.isNotEmpty(apiRequestSchema)) {
            List<ApiRequestField> requestFields = apiRequestFieldMapper.selectList(new LambdaQueryWrapper<ApiRequestField>()
                    .eq(ApiRequestField::getSchemaId, apiRequestSchema.getId()));
            apiData.setRequestSchemaFields(requestFields);
        }
        ApiResponseSchema apiResponseSchema = apiResponseSchemaMapper.selectOne(new LambdaQueryWrapper<ApiResponseSchema>()
                .eq(ApiResponseSchema::getApiId, api.getId()).last("limit 1"));
        apiData.setResponseSchema(apiResponseSchema);
        if (ObjectUtils.isNotEmpty(apiResponseSchema)) {
            List<ApiResponseField> responseFields = apiResponseFieldMapper.selectList(new LambdaQueryWrapper<ApiResponseField>()
                    .eq(ApiResponseField::getSchemaId, apiResponseSchema.getId()));
            apiData.setResponseSchemaFields(responseFields);
        }
        return apiData;
    }

    @Override
    public Api getApiByModelCode(String appId, String modelCode) {
        return baseMapper.selectOne(new LambdaQueryWrapper<Api>().eq(Api::getAppId, appId)
                .eq(Api::getModelCode, modelCode).last("limit 1"));
    }
}
