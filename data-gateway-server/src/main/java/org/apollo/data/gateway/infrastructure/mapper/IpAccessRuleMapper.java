package org.apollo.data.gateway.infrastructure.mapper;

import org.apollo.data.gateway.infrastructure.entity.system.IpAccessRule;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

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

}
