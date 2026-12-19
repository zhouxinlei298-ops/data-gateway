package org.apollo.data.gateway.domain.repository.api;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.system.TenantAPI;
import org.apollo.gateway.common.entity.ApiData;

import java.util.Collection;
import java.util.List;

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
     * 查询API数据信息集合
     *
     * @param api API接口定义
     * @return List<ApiData>
     */
    List<ApiData> getApiDataList(Api api);

    /**
     * 根据应用ID和模型编码查询API接口定义
     *
     * @param appId     应用ID
     * @param modelCode 模型编码
     * @return Api
     */
    Api getApiByModelCode(String appId, String modelCode);

    /**
     * 按应用ID集合与模型编码集合批量查询API接口定义；两个维度分别 IN 匹配，
     * 结果可能包含非精确组合，由调用方按 appId + modelCode 过滤。不走单条缓存。
     *
     * @param appIdList     应用ID集合
     * @param modelCodeList 模型编码集合
     * @return List<Api>
     */
    List<Api> listByAppIdAndModelCodeIn(Collection<String> appIdList, Collection<String> modelCodeList);

    /**
     * 根据应用ID和模型编码统计API接口定义数量
     *
     * @param appId     应用ID
     * @param modelCode 模型编码
     * @return Long
     */
    Long countApiByModelCode(String appId, String modelCode);

    /**
     * 根据租户ID集合查询API数量
     *
     * @param tenantIdList 租户ID集合
     * @return List<TenantAPI>
     */
    List<TenantAPI> listByTenantIdList(List<String> tenantIdList);

    /**
     * 清除API数据缓存
     *
     * @param apiId API接口定义ID
     */
    void clearApiDataCache(Long apiId);

    /**
     * 按删除前快照键清除API数据与API接口定义缓存；不回查数据库，适用于记录已被删除的场景。
     *
     * @param tenantId  租户ID
     * @param appId     应用ID
     * @param modelCode 模型编码
     */
    void clearApiDataCache(String tenantId, String appId, String modelCode);

    /**
     * 清除租户下API接口定义和数据缓存。
     *
     * @param tenantId 租户ID
     */
    void clearApiDataCacheByTenantId(String tenantId);

    /**
     * 清除API接口定义缓存
     *
     * @param appId     应用ID
     * @param modelCode 模型编码
     */
    void clearApiByModelCodeCache(String appId, String modelCode);

    void deleteByTenantId(String tenantId);
}
