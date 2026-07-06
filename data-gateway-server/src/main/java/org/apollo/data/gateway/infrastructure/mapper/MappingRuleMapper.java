package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;

/**
 * <p>
 * 映射通用规则 Mapper
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-22 08:48:33
 */
@Mapper
public interface MappingRuleMapper extends BaseMapper<MappingRule> {
}
