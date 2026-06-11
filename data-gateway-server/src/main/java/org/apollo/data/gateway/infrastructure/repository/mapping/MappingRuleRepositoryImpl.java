package org.apollo.data.gateway.infrastructure.repository.mapping;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.mapping.MappingRuleRepository;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;
import org.apollo.data.gateway.infrastructure.mapper.MappingRuleMapper;
import org.springframework.stereotype.Repository;

/**
 * 映射通用规则仓储实现。
 */
@Repository
public class MappingRuleRepositoryImpl extends ServiceImpl<MappingRuleMapper, MappingRule> implements MappingRuleRepository {
}
