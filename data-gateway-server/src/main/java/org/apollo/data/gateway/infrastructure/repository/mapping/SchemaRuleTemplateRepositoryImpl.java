package org.apollo.data.gateway.infrastructure.repository.mapping;

import org.apollo.data.gateway.infrastructure.entity.mapping.SchemaRuleTemplate;
import org.apollo.data.gateway.infrastructure.mapper.SchemaRuleTemplateMapper;
import org.apollo.data.gateway.domain.repository.mapping.SchemaRuleTemplateRepository;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 结构规则模板 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-12-30
 */
@Repository
public class SchemaRuleTemplateRepositoryImpl extends ServiceImpl<SchemaRuleTemplateMapper, SchemaRuleTemplate>
        implements SchemaRuleTemplateRepository {

    @Override
    public SchemaRuleTemplate lockByCode(String templateCode) {
        return baseMapper.lockByCode(templateCode);
    }

    @Override
    public long countReferences(Long id) {
        return baseMapper.countRequestDataReferences(id)
                + baseMapper.countResponseResultReferences(id)
                + baseMapper.countResponseDataReferences(id)
                + baseMapper.countTargetParamRuleReferences(id);
    }

    @Override
    public List<Map<String, Object>> listApiReferences(Long id) {
        return baseMapper.selectApiReferences(id);
    }

    @Override
    public List<Map<String, Object>> listTaskReferences(Long id) {
        return baseMapper.selectTaskReferences(id);
    }

    @Override
    public int switchApiColumn(String column, Long sourceId, Long targetId, String definition) {
        return baseMapper.switchApiColumn(column, sourceId, targetId, definition);
    }

    @Override
    public int switchTaskReferences(Long sourceId, Long targetId, String definition) {
        return baseMapper.switchTaskReferences(sourceId, targetId, definition);
    }

    @Override
    public List<Map<String, Object>> listReferenceCounts() {
        return baseMapper.selectReferenceCounts();
    }

    @Override
    public List<String> listEnabledVariableKeys(String tenantId, String appId) {
        return baseMapper.selectEnabledVariableKeys(tenantId, appId);
    }
}
