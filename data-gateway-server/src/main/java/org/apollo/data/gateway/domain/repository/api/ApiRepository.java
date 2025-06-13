package org.apollo.data.gateway.domain.repository.api;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.api.ApiData;

/**
 * <p>
 * API接口定义 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface ApiRepository extends IService<Api> {

    /**
     * 根据应用ID和模型编码查询API数据信息
     *
     * @param appId     应用ID
     * @param modelCode 模型编码
     * @return ApiData
     */
    ApiData getApiDataByModelCode(String appId, String modelCode);

    /**
     * 根据应用ID和模型编码查询API接口定义
     *
     * @param appId     应用ID
     * @param modelCode 模型编码
     * @return Api
     */
    Api getApiByModelCode(String appId, String modelCode);
}
