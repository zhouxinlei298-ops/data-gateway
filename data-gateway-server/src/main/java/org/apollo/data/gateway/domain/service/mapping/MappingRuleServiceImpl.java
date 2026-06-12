package org.apollo.data.gateway.domain.service.mapping;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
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
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleTemplateParamResolver;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

/**
 * 映射通用规则服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MappingRuleServiceImpl implements MappingRuleService {

    private static final Set<String> BUILTIN_RULE_CODES = Set.of(
            "DEFAULT_FIELD_MAPPING_VALUE",
            "DEFAULT_STATIC_VALUE",
            "DEFAULT_CONFIG_VALUE",
            "DEFAULT_EXPRESSION_VALUE",
            "CONDITION_SOURCE_EQ_VALUE",
            "CONDITION_SOURCE_NOT_EMPTY",
            "COMPOSE_SEPARATOR_VALUE",
            "TYPE_DATE_FORMAT_VALUE",
            "TYPE_DECIMAL_SCALE_VALUE",
            "TYPE_BOOLEAN_NORMALIZE_VALUE",
            "TYPE_NUMBER_NORMALIZE_VALUE"
    );

    private final MappingRuleRepository mappingRuleRepository;
    private final FieldMappingRepository fieldMappingRepository;
    private final MappingRuleConfigParser mappingRuleConfigParser;
    private final MappingRuleTemplateParamResolver mappingRuleTemplateParamResolver;

    @Override
    public Page<MappingRuleVO> page(Page<MappingRule> page, MappingRuleDTO dto) {
        LambdaQueryWrapper<MappingRule> wrapper = buildQueryWrapper(dto);
        wrapper.orderByDesc(MappingRule::getCreatedAt);
        Page<MappingRule> resultPage = mappingRuleRepository.page(page, wrapper);
        Page<MappingRuleVO> voPage = MappingRuleConvert.INSTANCE.convertMappingRuleVoPage(resultPage);
        voPage.getRecords().forEach(this::fillBuiltinStatus);
        return voPage;
    }

    @Override
    public List<MappingRuleVO> list(MappingRuleDTO dto) {
        LambdaQueryWrapper<MappingRule> wrapper = buildQueryWrapper(dto);
        wrapper.orderByDesc(MappingRule::getCreatedAt);
        List<MappingRule> list = mappingRuleRepository.list(wrapper);
        List<MappingRuleVO> voList = MappingRuleConvert.INSTANCE.convertMappingRuleVoList(list);
        voList.forEach(this::fillBuiltinStatus);
        return voList;
    }

    @Override
    public MappingRuleVO getById(Long id) {
        MappingRule entity = mappingRuleRepository.getById(id);
        ArgumentAssert.notNull(entity, "映射规则不存在");
        MappingRuleVO vo = MappingRuleConvert.INSTANCE.convertMappingRuleVo(entity);
        fillBuiltinStatus(vo);
        return vo;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(MappingRuleSaveDTO dto) {
        String templateParams = validateRule(dto.getRuleCode(), dto.getRuleName(), dto.getRuleType(), dto.getRuleConfig(), dto.getTemplateParams());
        dto.setTemplateParams(templateParams);
        MappingRule entity = MappingRuleConvert.INSTANCE.convertMappingRule(dto);
        return mappingRuleRepository.save(entity);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(MappingRuleUpdateDTO dto) {
        ArgumentAssert.notNull(dto.getId(), "id不能为空");
        String templateParams = validateRule(dto.getRuleCode(), dto.getRuleName(), dto.getRuleType(), dto.getRuleConfig(), dto.getTemplateParams());
        dto.setTemplateParams(templateParams);
        MappingRule entity = MappingRuleConvert.INSTANCE.convertMappingRule(dto);
        entity.setSourceTemplateId(null);
        UpdateWrapper<MappingRule> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", dto.getId())
                .set("source_template_id", dto.getSourceTemplateId());
        boolean updated = mappingRuleRepository.update(entity, updateWrapper);
        clearAffectedFieldMappingCache(dto.getId());
        return updated;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        ArgumentAssert.notNull(id, "id不能为空");
        MappingRule mappingRule = mappingRuleRepository.getById(id);
        if (mappingRule != null && isBuiltinRule(mappingRule.getRuleCode())) {
            throw new IllegalArgumentException("系统内置映射规则不允许删除");
        }
        clearAffectedFieldMappingCache(id);
        return mappingRuleRepository.removeById(id);
    }

    private void fillBuiltinStatus(MappingRuleVO vo) {
        boolean builtin = vo != null && isBuiltinRule(vo.getRuleCode());
        if (vo != null) {
            vo.setBuiltin(builtin);
            vo.setDeletable(!builtin);
        }
    }

    private boolean isBuiltinRule(String ruleCode) {
        return BUILTIN_RULE_CODES.contains(ruleCode);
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
        if (dto.getSourceTemplateId() != null) {
            wrapper.eq(MappingRule::getSourceTemplateId, dto.getSourceTemplateId());
        }
        if (dto.getStatus() != null) {
            wrapper.eq(MappingRule::getStatus, dto.getStatus());
        }
        return wrapper;
    }

    private String validateRule(String ruleCode, String ruleName, String ruleType, String ruleConfig, String templateParams) {
        ArgumentAssert.notEmpty(ruleCode, "规则编码不能为空");
        ArgumentAssert.notEmpty(ruleName, "规则名称不能为空");
        ArgumentAssert.notEmpty(ruleType, "规则类型不能为空");
        ArgumentAssert.notEmpty(ruleConfig, "规则配置不能为空");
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
        return mappingRuleTemplateParamResolver.resolve(ruleType, ruleConfig, templateParams);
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
