package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRuleTemplate;

/**
 * 映射规则模板 Mapper。
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MappingRuleTemplateMapper extends BaseMapper<MappingRuleTemplate> {
}
