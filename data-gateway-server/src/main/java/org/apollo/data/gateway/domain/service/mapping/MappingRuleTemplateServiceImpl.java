package org.apollo.data.gateway.domain.service.mapping;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.mapping.MappingRuleTemplateService;
import org.apollo.data.gateway.domain.convert.mapping.MappingRuleTemplateConvert;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleTemplateQuery;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleTemplateVO;
import org.apollo.data.gateway.domain.repository.mapping.MappingRuleTemplateRepository;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRuleTemplate;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleTemplateValidator;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleType;
import org.springframework.stereotype.Service;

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

    @Override
    public List<MappingRuleTemplateVO> list(MappingRuleTemplateQuery query) {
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
        List<MappingRuleTemplate> templates = mappingRuleTemplateRepository.list(wrapper);
        templates.forEach(mappingRuleTemplateValidator::validateTemplate);
        return MappingRuleTemplateConvert.INSTANCE.convertMappingRuleTemplateVoList(templates);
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

    private void validateRuleType(String ruleType) {
        try {
            MappingRuleType.valueOf(ruleType);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("不支持的映射规则类型：" + ruleType, ex);
        }
    }
}
