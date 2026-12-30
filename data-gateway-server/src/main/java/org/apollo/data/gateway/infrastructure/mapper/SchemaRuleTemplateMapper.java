package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.mapping.SchemaRuleTemplate;

/**
 * <p>
 * 结构规则模板 Mapper 接口
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-12-30 15:15:27
 */
@Mapper
public interface SchemaRuleTemplateMapper extends BaseMapper<SchemaRuleTemplate> {

}
