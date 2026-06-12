package org.apollo.data.gateway.infrastructure.repository.mapping;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.mapping.MappingRuleTemplateRepository;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRuleTemplate;
import org.apollo.data.gateway.infrastructure.mapper.MappingRuleTemplateMapper;
import org.springframework.stereotype.Repository;

/**
 * 映射规则模板仓储实现。
 */
@Repository
public class MappingRuleTemplateRepositoryImpl extends ServiceImpl<MappingRuleTemplateMapper, MappingRuleTemplate>
        implements MappingRuleTemplateRepository {
}
