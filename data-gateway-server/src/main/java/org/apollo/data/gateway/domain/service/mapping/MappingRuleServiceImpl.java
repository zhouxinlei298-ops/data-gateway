package org.apollo.data.gateway.domain.service.mapping;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.mapping.MappingRuleService;
import org.apollo.data.gateway.domain.convert.mapping.MappingRuleConvert;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleVO;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.MappingRuleRepository;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleConfigParser;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleType;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 映射通用规则服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MappingRuleServiceImpl implements MappingRuleService {

    private final MappingRuleRepository mappingRuleRepository;
    private final FieldMappingRepository fieldMappingRepository;
    private final MappingRuleConfigParser mappingRuleConfigParser;

    @Override
    public Page<MappingRuleVO> page(Page<MappingRule> page, MappingRuleDTO dto) {
        LambdaQueryWrapper<MappingRule> wrapper = buildQueryWrapper(dto);
        wrapper.orderByDesc(MappingRule::getCreatedAt);
        Page<MappingRule> resultPage = mappingRuleRepository.page(page, wrapper);
        return MappingRuleConvert.INSTANCE.convertMappingRuleVoPage(resultPage);
    }

    @Override
    public List<MappingRuleVO> list(MappingRuleDTO dto) {
        LambdaQueryWrapper<MappingRule> wrapper = buildQueryWrapper(dto);
        wrapper.orderByDesc(MappingRule::getCreatedAt);
        List<MappingRule> list = mappingRuleRepository.list(wrapper);
        return MappingRuleConvert.INSTANCE.convertMappingRuleVoList(list);
    }

    @Override
    public MappingRuleVO getById(Long id) {
        MappingRule entity = mappingRuleRepository.getById(id);
        ArgumentAssert.notNull(entity, "映射规则不存在");
        return MappingRuleConvert.INSTANCE.convertMappingRuleVo(entity);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(MappingRuleSaveDTO dto) {
        validateRule(dto.getRuleCode(), dto.getRuleName(), dto.getRuleType(), dto.getRuleConfig(), dto.getTemplateParams());
        MappingRule entity = MappingRuleConvert.INSTANCE.convertMappingRule(dto);
        return mappingRuleRepository.save(entity);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(MappingRuleUpdateDTO dto) {
        ArgumentAssert.notNull(dto.getId(), "id不能为空");
        validateRule(dto.getRuleCode(), dto.getRuleName(), dto.getRuleType(), dto.getRuleConfig(), dto.getTemplateParams());
        MappingRule entity = MappingRuleConvert.INSTANCE.convertMappingRule(dto);
        LambdaUpdateWrapper<MappingRule> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(MappingRule::getId, dto.getId());
        boolean updated = mappingRuleRepository.update(entity, updateWrapper);
        clearAffectedFieldMappingCache(dto.getId());
        return updated;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        ArgumentAssert.notNull(id, "id不能为空");
        clearAffectedFieldMappingCache(id);
        return mappingRuleRepository.removeById(id);
    }

    private LambdaQueryWrapper<MappingRule> buildQueryWrapper(MappingRuleDTO dto) {
        LambdaQueryWrapper<MappingRule> wrapper = new LambdaQueryWrapper<>();
        if (dto == null) {
            return wrapper;
        }
        if (dto.getRuleCode() != null) {
            wrapper.like(MappingRule::getRuleCode, dto.getRuleCode());
        }
        if (dto.getRuleName() != null) {
            wrapper.like(MappingRule::getRuleName, dto.getRuleName());
        }
        if (dto.getRuleType() != null) {
            wrapper.eq(MappingRule::getRuleType, dto.getRuleType());
        }
        if (dto.getStatus() != null) {
            wrapper.eq(MappingRule::getStatus, dto.getStatus());
        }
        return wrapper;
    }

    private void validateRule(String ruleCode, String ruleName, String ruleType, String ruleConfig, String templateParams) {
        ArgumentAssert.notEmpty(ruleCode, "规则编码不能为空");
        ArgumentAssert.notEmpty(ruleName, "规则名称不能为空");
        ArgumentAssert.notEmpty(ruleType, "规则类型不能为空");
        ArgumentAssert.notEmpty(ruleConfig, "规则配置不能为空");
        validateTemplateParams(templateParams);
        MappingRule rule = new MappingRule()
                .setRuleType(ruleType)
                .setRuleConfig(ruleConfig);
        MappingRuleType type;
        try {
            type = MappingRuleType.valueOf(ruleType);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("不支持的映射规则类型：" + ruleType, ex);
        }
        switch (type) {
            case DEFAULT -> mappingRuleConfigParser.parseDefaultValueRule(rule);
            case CONDITION -> mappingRuleConfigParser.parseConditionRule(rule);
            case COMPOSE -> mappingRuleConfigParser.parseComposeRule(rule);
            case TYPE_CONVERSION -> mappingRuleConfigParser.parseTypeConversionRule(rule);
            default -> throw new IllegalArgumentException("不支持的映射规则类型：" + ruleType);
        }
    }

    private void validateTemplateParams(String templateParams) {
        if (templateParams == null || templateParams.isBlank()) {
            return;
        }
        try {
            DataMappingRequestResolver.OBJECT_MAPPER.readTree(templateParams);
        } catch (Exception ex) {
            throw new IllegalArgumentException("模板参数配置不是合法JSON", ex);
        }
    }

    private void clearAffectedFieldMappingCache(Long ruleId) {
        List<FieldMapping> fieldMappingList = fieldMappingRepository.list(new LambdaQueryWrapper<FieldMapping>()
                .and(wrapper -> wrapper
                        .eq(FieldMapping::getDefaultRuleId, ruleId)
                        .or()
                        .eq(FieldMapping::getConditionRuleId, ruleId)
                        .or()
                        .eq(FieldMapping::getComposeRuleId, ruleId)
                        .or()
                        .eq(FieldMapping::getTypeConversionRuleId, ruleId)));
        fieldMappingList.stream()
                .map(FieldMapping::getMappingId)
                .distinct()
                .forEach(fieldMappingRepository::clearFieldMappingCache);
    }
}
