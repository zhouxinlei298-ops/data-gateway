package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationCrypto;

/**
 * <p>
 * 应用加密配置 Mapper 接口
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface ApplicationCryptoMapper extends BaseMapper<ApplicationCrypto> {

    @InterceptorIgnore(tenantLine = "true")
    @Delete("DELETE FROM sys_application_crypto WHERE tenant_id = #{tenantId};")
    void deleteByTenantId(String tenantId);
}
