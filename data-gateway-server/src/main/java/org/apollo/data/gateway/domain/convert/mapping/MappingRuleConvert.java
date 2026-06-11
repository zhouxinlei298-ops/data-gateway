package org.apollo.data.gateway.domain.convert.mapping;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleVO;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 映射通用规则转换器。
 */
@Mapper
public interface MappingRuleConvert {

    MappingRuleConvert INSTANCE = Mappers.getMapper(MappingRuleConvert.class);

    MappingRule convertMappingRule(MappingRuleDTO dto);

    MappingRule convertMappingRule(MappingRuleSaveDTO dto);

    MappingRule convertMappingRule(MappingRuleUpdateDTO dto);

    MappingRuleVO convertMappingRuleVo(MappingRule entity);

    List<MappingRuleVO> convertMappingRuleVoList(List<MappingRule> entities);

    Page<MappingRuleVO> convertMappingRuleVoPage(Page<MappingRule> page);
}
