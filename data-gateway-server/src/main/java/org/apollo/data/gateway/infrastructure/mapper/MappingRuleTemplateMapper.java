package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRuleTemplate;

/**
 * <p>
 * 映射规则模板 Mapper
 * </p>
 * @author zhouxinlei
 * @since 2026-06-22 08:48:43
 * @version 1.0
 */
@Mapper
public interface MappingRuleTemplateMapper extends BaseMapper<MappingRuleTemplate> {
}
