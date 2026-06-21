package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.system.IpAccessRule;

import java.util.List;

/**
 * <p>
 * IP访问规则 Mapper 接口
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-29
 */
@Mapper
public interface IpAccessRuleMapper extends BaseMapper<IpAccessRule> {

    /**
     * 根据appId查询IP访问规则
     *
     * @param appId appId
     * @return List<IpAccessRule>
     */
    @InterceptorIgnore(tenantLine = "true")
    List<IpAccessRule> listByAppId(String appId);

    @InterceptorIgnore(tenantLine = "true")
    @Delete("DELETE FROM sys_ip_access_rule WHERE tenant_id = #{tenantId};")
    void deleteByTenantId(String tenantId);
}
