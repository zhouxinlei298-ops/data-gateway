package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.gateway.common.entity.ApplicationData;

import java.util.List;

/**
 * <p>
 * 应用信息 Mapper 接口
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface ApplicationMapper extends BaseMapper<Application> {

    /**
     * 根据appId查询应用信息
     *
     * @param appId 应用ID
     * @return ApplicationData
     */
    @InterceptorIgnore(tenantLine = "true")
    ApplicationData selectApplicationDataByAppId(String appId);

    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM sys_application WHERE is_delete = 0 AND app_id =  #{appId}")
    Application selectByAppId(String appId);

    @InterceptorIgnore(tenantLine = "true")
    @Delete("DELETE FROM sys_application WHERE tenant_id = #{tenantId};")
    void deleteByTenantId(String tenantId);

    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM sys_application WHERE is_delete = 0 AND tenant_id = #{tenantId};")
    List<Application> selectByTenantId(String tenantId);
}
