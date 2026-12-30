package org.apollo.data.gateway.domain.service.mapping;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.lock.annotation.DistributedLock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.mapping.MappingRuleTemplateService;
import org.apollo.data.gateway.domain.convert.mapping.MappingRuleTemplateConvert;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleTemplateQuery;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleTemplateSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleTemplateUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingModeVO;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleSkeletonVO;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleTemplateVO;
import org.apollo.data.gateway.domain.repository.mapping.MappingRuleTemplateRepository;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRuleTemplate;
import org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockFailureStrategy;
import org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys;
import org.apollo.data.gateway.infrastructure.framework.mapping.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

/**
 * 映射规则模板服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MappingRuleTemplateServiceImpl implements MappingRuleTemplateService {

    private final MappingRuleTemplateRepository mappingRuleTemplateRepository;
    private final MappingRuleTemplateValidator mappingRuleTemplateValidator;
    private final MappingRuleSkeletonProvider mappingRuleSkeletonProvider;

    @Override
    public Page<MappingRuleTemplateVO> page(Page<MappingRuleTemplate> page, MappingRuleTemplateQuery query) {
        LambdaQueryWrapper<MappingRuleTemplate> wrapper = buildQueryWrapper(query);
        Page<MappingRuleTemplate> resultPage = mappingRuleTemplateRepository.page(page, wrapper);
        resultPage.getRecords().forEach(mappingRuleTemplateValidator::validateTemplate);
        return MappingRuleTemplateConvert.INSTANCE.convertMappingRuleTemplateVoPage(resultPage);
    }

    @Override
    public List<MappingRuleTemplateVO> list(MappingRuleTemplateQuery query) {
        LambdaQueryWrapper<MappingRuleTemplate> wrapper = buildQueryWrapper(query);
        List<MappingRuleTemplate> templates = mappingRuleTemplateRepository.list(wrapper);
        templates.forEach(mappingRuleTemplateValidator::validateTemplate);
        return MappingRuleTemplateConvert.INSTANCE.convertMappingRuleTemplateVoList(templates);
    }

    @Override
    public MappingRuleTemplateVO getById(Long id) {
        ArgumentAssert.notNull(id, "模板ID不能为空");
        MappingRuleTemplate template = mappingRuleTemplateRepository.getById(id);
        ArgumentAssert.notNull(template, "映射规则模板不存在");
        mappingRuleTemplateValidator.validateTemplate(template);
        return MappingRuleTemplateConvert.INSTANCE.convertMappingRuleTemplateVo(template);
    }

    @Override
    public MappingRuleTemplateVO getByTemplateCode(String templateCode) {
        ArgumentAssert.notEmpty(templateCode, "模板编码不能为空");
        MappingRuleTemplate template = mappingRuleTemplateRepository.getOne(new LambdaQueryWrapper<MappingRuleTemplate>()
                .eq(MappingRuleTemplate::getTemplateCode, templateCode)
                .last("LIMIT 1"));
        ArgumentAssert.notNull(template, "映射规则模板不存在");
        mappingRuleTemplateValidator.validateTemplate(template);
        return MappingRuleTemplateConvert.INSTANCE.convertMappingRuleTemplateVo(template);
    }

    @Override
    public List<MappingRuleSkeletonVO> listSkeletons() {
        return mappingRuleSkeletonProvider.list();
    }

    @Override
    public List<MappingModeVO> listMappingModes() {
        return Arrays.stream(MappingModeEnum.values())
                .map(this::buildMappingModeVO)
                .toList();
    }

    @Override
    @DistributedLock(name = "mapping-rule-template-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).MAPPING_RULE_TEMPLATE",
            expire = 30_000, acquireTimeout = 3_000, failureStrategy = ManagementLockFailureStrategy.class)
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(MappingRuleTemplateSaveDTO dto) {
        validateTemplateFields(dto.getTemplateCode(), dto.getTemplateName(), dto.getRuleType(), dto.getRuleConfig());
        MappingRuleTemplate exists = mappingRuleTemplateRepository.getOne(new LambdaQueryWrapper<MappingRuleTemplate>()
                .eq(MappingRuleTemplate::getTemplateCode, dto.getTemplateCode())
                .last("LIMIT 1"));
        ArgumentAssert.isNull(exists, "模板编码已存在");
        MappingRuleTemplate entity = MappingRuleTemplateConvert.INSTANCE.convertMappingRuleTemplate(dto);
        if (entity.getStatus() == null) {
            entity.setStatus(true);
        }
        if (entity.getSort() == null) {
            entity.setSort(0);
        }
        mappingRuleTemplateValidator.validateTemplate(entity);
        return mappingRuleTemplateRepository.save(entity);
    }

    @Override
    @DistributedLock(name = "mapping-rule-template-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).MAPPING_RULE_TEMPLATE",
            expire = 30_000, acquireTimeout = 3_000, failureStrategy = ManagementLockFailureStrategy.class)
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(MappingRuleTemplateUpdateDTO dto) {
        ArgumentAssert.notNull(dto.getId(), "模板ID不能为空");
        validateTemplateFields(dto.getTemplateCode(), dto.getTemplateName(), dto.getRuleType(), dto.getRuleConfig());
        MappingRuleTemplate original = mappingRuleTemplateRepository.getById(dto.getId());
        ArgumentAssert.notNull(original, "映射规则模板不存在");
        MappingRuleTemplate exists = mappingRuleTemplateRepository.getOne(new LambdaQueryWrapper<MappingRuleTemplate>()
                .eq(MappingRuleTemplate::getTemplateCode, dto.getTemplateCode())
                .ne(MappingRuleTemplate::getId, dto.getId())
                .last("LIMIT 1"));
        ArgumentAssert.isNull(exists, "模板编码已存在");
        MappingRuleTemplate entity = MappingRuleTemplateConvert.INSTANCE.convertMappingRuleTemplate(dto);
        if (entity.getStatus() == null) {
            entity.setStatus(true);
        }
        if (entity.getSort() == null) {
            entity.setSort(0);
        }
        mappingRuleTemplateValidator.validateTemplate(entity);
        return mappingRuleTemplateRepository.updateById(entity);
    }

    @Override
    @DistributedLock(name = "mapping-rule-template-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).MAPPING_RULE_TEMPLATE",
            expire = 30_000, acquireTimeout = 3_000, failureStrategy = ManagementLockFailureStrategy.class)
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateStatus(Long id, Boolean status) {
        ArgumentAssert.notNull(id, "模板ID不能为空");
        ArgumentAssert.notNull(status, "模板状态不能为空");
        MappingRuleTemplate template = mappingRuleTemplateRepository.getById(id);
        ArgumentAssert.notNull(template, "映射规则模板不存在");
        if (status) {
            mappingRuleTemplateValidator.validateTemplate(template);
        }
        MappingRuleTemplate updateEntity = new MappingRuleTemplate()
                .setId(id)
                .setStatus(status);
        return mappingRuleTemplateRepository.updateById(updateEntity);
    }

    private void validateTemplateFields(String templateCode, String templateName, String ruleType, String ruleConfig) {
        ArgumentAssert.notEmpty(templateCode, "模板编码不能为空");
        ArgumentAssert.notEmpty(templateName, "模板名称不能为空");
        ArgumentAssert.notEmpty(ruleType, "规则类型不能为空");
        ArgumentAssert.notEmpty(ruleConfig, "规则配置不能为空");
        validateRuleType(ruleType);
    }

    private LambdaQueryWrapper<MappingRuleTemplate> buildQueryWrapper(MappingRuleTemplateQuery query) {
        LambdaQueryWrapper<MappingRuleTemplate> wrapper = new LambdaQueryWrapper<>();
        if (query != null && query.getRuleType() != null) {
            validateRuleType(query.getRuleType());
            wrapper.eq(MappingRuleTemplate::getRuleType, query.getRuleType());
        }
        if (query != null && query.getStatus() != null) {
            wrapper.eq(MappingRuleTemplate::getStatus, query.getStatus());
        }
        wrapper.orderByAsc(MappingRuleTemplate::getSort)
                .orderByAsc(MappingRuleTemplate::getId);
        return wrapper;
    }

    private void validateRuleType(String ruleType) {
        try {
            MappingRuleType.valueOf(ruleType);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("不支持的映射规则类型：" + ruleType, ex);
        }
    }

    private MappingModeVO buildMappingModeVO(MappingModeEnum mode) {
        MappingModeCapability capability = mode.getCapability();
        return new MappingModeVO()
                .setCode(mode.getCode())
                .setLabel(mode.getMessage())
                .setCapability(new MappingModeVO.Capability()
                        .setSourceValue(capability.sourceValue())
                        .setStaticValue(capability.staticValue())
                        .setValueMapping(capability.valueMapping())
                        .setDefaultRule(capability.defaultRule())
                        .setConditionRule(capability.conditionRule())
                        .setComposeRule(capability.composeRule())
                        .setTypeConversionRule(capability.typeConversionRule()))
                .setSupportedRuleTypes(capability.supportedRuleTypes().stream()
                        .map(Enum::name)
                        .toList());
    }
}
