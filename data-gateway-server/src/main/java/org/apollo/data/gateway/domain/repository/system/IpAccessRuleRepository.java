package org.apollo.data.gateway.domain.repository.system;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.system.IpAccessRule;

import java.util.List;

/**
 * <p>
 * IP访问规则 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-29
 */
public interface IpAccessRuleRepository extends IService<IpAccessRule> {

    /**
     * 根据应用ID查询IP访问规则列表
     *
     * @param appId 应用ID
     * @return List<IpAccessRule>
     */
    List<IpAccessRule> listByAppId(String appId);

    void clearIpAccessRuleCache(String appId);

    void deleteByTenantId(String tenantId);
}
