package org.apollo.data.gateway.infrastructure.mapper;

import java.util.List;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apollo.data.gateway.infrastructure.entity.system.TenantSmsConfig;

/**
 * <p>
 * 租户短信配置挂载 Mapper 接口
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 11:46:37
 * @see BaseMapper
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface TenantSmsConfigMapper extends BaseMapper<TenantSmsConfig> {

    /**
     * 显式按租户查询；类级注解确保管理端和开放端都不会被当前租户上下文改写查询范围。
     *
     * @param tenantId 租户ID
     * @return 已启用挂载列表
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("""
            SELECT id, tenant_id, sms_config_id, is_default, status, mounted_by, mounted_at,
                   created_by, created_at, updated_by, updated_at
            FROM sys_tenant_sms_config
            WHERE tenant_id = #{tenantId} AND status = 1
            ORDER BY is_default DESC, id ASC
            """)
    List<TenantSmsConfig> selectEnabledByTenantId(@Param("tenantId") String tenantId);

}
