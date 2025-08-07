package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;

/**
 * <p>
 * API响应字段定义 Mapper 接口
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface ApiResponseFieldMapper extends BaseMapper<ApiResponseField> {

    @InterceptorIgnore(tenantLine = "true")
    @Delete("DELETE FROM sys_api_response_field WHERE tenant_id = #{tenantId};")
    void deleteByTenantId(String tenantId);
}
