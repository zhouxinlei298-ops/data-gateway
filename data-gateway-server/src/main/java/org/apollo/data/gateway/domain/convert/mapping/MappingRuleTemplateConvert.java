package org.apollo.data.gateway.domain.convert.mapping;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleTemplateVO;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleTemplateSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleTemplateUpdateDTO;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRuleTemplate;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 映射规则模板转换器。
 */
@Mapper
public interface MappingRuleTemplateConvert {

    MappingRuleTemplateConvert INSTANCE = Mappers.getMapper(MappingRuleTemplateConvert.class);

    MappingRuleTemplateVO convertMappingRuleTemplateVo(MappingRuleTemplate entity);

    MappingRuleTemplate convertMappingRuleTemplate(MappingRuleTemplateSaveDTO dto);

    MappingRuleTemplate convertMappingRuleTemplate(MappingRuleTemplateUpdateDTO dto);

    List<MappingRuleTemplateVO> convertMappingRuleTemplateVoList(List<MappingRuleTemplate> entities);

    Page<MappingRuleTemplateVO> convertMappingRuleTemplateVoPage(Page<MappingRuleTemplate> page);
}
