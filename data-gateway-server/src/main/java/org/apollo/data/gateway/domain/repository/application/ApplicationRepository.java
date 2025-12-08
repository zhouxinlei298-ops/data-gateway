package org.apollo.data.gateway.domain.repository.application;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.gateway.common.entity.ApplicationData;

import java.util.List;

/**
 * <p>
 * 应用信息 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface ApplicationRepository extends IService<Application> {

    /**
     * 根据appId查询应用信息数据
     *
     * @param appId 应用ID
     * @return ApplicationData
     */
    ApplicationData getApplicationDataByAppId(String appId);

    /**
     * 根据appId查询应用信息
     *
     * @param appId 应用ID
     * @return ApplicationData
     */
    Application getByAppId(String appId);

    /**
     * 根据appId查询应用信息(DB)
     *
     * @param appId 应用ID
     * @return ApplicationData
     */
    Application getDbByAppId(String appId);

    /**
     * 根据应用类型查询应用信息
     *
     * @param appType 应用类型
     * @return Application
     */
    Application getByAppType(String appType);

    /**
     * 根据应用类型列表查询应用信息列表
     *
     * @param appTypeList 应用类型列表
     * @return Application
     */
    List<Application> listByAppTypeList(List<String> appTypeList);

    /**
     * 删除应用数据缓存
     *
     * @param appId 应用ID
     */
    void clearApplicationDataCache(String appId);

    /**
     * 删除应用缓存
     *
     * @param tenantId 租户ID
     * @param appId    应用ID
     */
    void clearApplicationCache(String tenantId, String appId);

    void deleteByTenantId(String tenantId);
}
