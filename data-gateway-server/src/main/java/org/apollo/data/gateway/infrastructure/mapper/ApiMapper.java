package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.system.TenantAPI;

import java.util.List;

/**
 * <p>
 * API接口定义 Mapper 接口
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface ApiMapper extends BaseMapper<Api> {

    /**
     * 根据租户ID集合查询API集合
     *
     * @param tenantIdList 租户ID集合
     * @return List<Api>
     */
    @InterceptorIgnore(tenantLine = "true")
    List<TenantAPI> listByTenantIdList(@Param(value = "tenantIdList") List<String> tenantIdList);

    @InterceptorIgnore(tenantLine = "true")
    @Delete("DELETE FROM sys_api WHERE tenant_id = #{tenantId};")
    void deleteByTenantId(String tenantId);
}
