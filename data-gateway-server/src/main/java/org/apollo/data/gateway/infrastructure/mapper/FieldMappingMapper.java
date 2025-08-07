package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;

/**
 * <p>
 * 字段映射关系表 Mapper 接口
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface FieldMappingMapper extends BaseMapper<FieldMapping> {

    @InterceptorIgnore(tenantLine = "true")
    @Delete("DELETE FROM sys_field_mapping WHERE tenant_id = #{tenantId};")
    void deleteByTenantId(String tenantId);
}
