package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;

/**
 * 映射通用规则 Mapper。
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MappingRuleMapper extends BaseMapper<MappingRule> {
}
