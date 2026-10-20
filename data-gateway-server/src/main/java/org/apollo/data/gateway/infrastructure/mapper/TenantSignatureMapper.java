package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apollo.data.gateway.infrastructure.entity.system.TenantSignature;

/**
 * <p>
 * 租户签名 Mapper 接口
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 21:22:41
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface TenantSignatureMapper extends BaseMapper<TenantSignature> {

    /**
     * 显式查询租户签名，包含禁用和逻辑删除记录。
     *
     * @param tenantId 租户ID
     * @return 租户签名；未登记时返回 {@code null}
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("""
            SELECT id, tenant_id, access_key_id, access_key_secret, sign_algorithm, key_version,
                   status, is_delete, created_by, created_at, updated_by, updated_at
            FROM sys_tenant_signature
            WHERE tenant_id = #{tenantId}
            LIMIT 1
            """)
    TenantSignature selectByTenantId(@Param("tenantId") String tenantId);

    /**
     * 显式按主键查询，包含逻辑删除记录。
     *
     * @param id 主键ID
     * @return 租户签名；不存在时返回 {@code null}
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("""
            SELECT id, tenant_id, access_key_id, access_key_secret, sign_algorithm, key_version,
                   status, is_delete, created_by, created_at, updated_by, updated_at
            FROM sys_tenant_signature
            WHERE id = #{id}
            LIMIT 1
            """)
    TenantSignature selectRawById(@Param("id") Long id);

    /**
     * 恢复逻辑删除行，保留原主键以满足租户唯一键。
     *
     * @param id 主键ID
     * @return 更新行数
     */
    @InterceptorIgnore(tenantLine = "true")
    @Update("""
            UPDATE sys_tenant_signature
            SET is_delete = 0
            WHERE id = #{id} AND is_delete = 1
            """)
    int restoreById(@Param("id") Long id);

    /**
     * 显式统计访问密钥占用，包含逻辑删除记录。
     *
     * @param accessKeyId 访问密钥ID
     * @param excludeId   唯一性校验排除的主键
     * @return 记录数
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("""
            SELECT COUNT(1)
            FROM sys_tenant_signature
            WHERE access_key_id = #{accessKeyId}
              AND (#{excludeId} IS NULL OR id != #{excludeId})
            """)
    int countRawByAccessKeyId(@Param("accessKeyId") String accessKeyId, @Param("excludeId") Long excludeId);

    /**
     * 显式统计其他租户占用，包含逻辑删除记录。
     *
     * @param tenantId  租户ID
     * @param excludeId 唯一性校验排除的主键
     * @return 记录数
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("""
            SELECT COUNT(1)
            FROM sys_tenant_signature
            WHERE tenant_id = #{tenantId}
              AND (#{excludeId} IS NULL OR id != #{excludeId})
            """)
    int countRawByTenantId(@Param("tenantId") String tenantId, @Param("excludeId") Long excludeId);
}
