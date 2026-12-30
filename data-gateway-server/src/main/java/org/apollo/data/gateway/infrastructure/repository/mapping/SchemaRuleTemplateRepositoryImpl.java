package org.apollo.data.gateway.infrastructure.repository.mapping;

import org.apollo.data.gateway.infrastructure.entity.mapping.SchemaRuleTemplate;
import org.apollo.data.gateway.infrastructure.mapper.SchemaRuleTemplateMapper;
import org.apollo.data.gateway.domain.repository.mapping.SchemaRuleTemplateRepository;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 结构规则模板 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-12-30 15:15:27
 */
@Repository
public class SchemaRuleTemplateRepositoryImpl extends ServiceImpl<SchemaRuleTemplateMapper, SchemaRuleTemplate> implements SchemaRuleTemplateRepository {

}
