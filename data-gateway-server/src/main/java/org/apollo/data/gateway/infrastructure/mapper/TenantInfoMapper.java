package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.system.TenantInfo;

/**
 * <p>
 * 租户信息 Mapper 接口
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface TenantInfoMapper extends BaseMapper<TenantInfo> {

    /**
     * 根据租户id删除租户信息
     *
     * @param tenantId 租户id
     * @return boolean
     */
    @Delete(value = "DELETE FROM tenant_info WHERE tenant_id = #{tenantId};")
    int deleteByTenantId(String tenantId);
}
