package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.mapping.DataMapping;

/**
 * <p>
 * 数据映射规则 Mapper 接口
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface DataMappingMapper extends BaseMapper<DataMapping> {

    @InterceptorIgnore(tenantLine = "true")
    @Delete("DELETE FROM sys_data_mapping WHERE tenant_id = #{tenantId};")
    void deleteByTenantId(String tenantId);
}
