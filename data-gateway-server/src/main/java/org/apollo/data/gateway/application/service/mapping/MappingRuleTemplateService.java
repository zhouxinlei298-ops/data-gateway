package org.apollo.data.gateway.application.service.mapping;

import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleTemplateQuery;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleTemplateSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleTemplateUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleTemplateVO;

import java.util.List;

/**
 * 映射规则模板服务。
 */
public interface MappingRuleTemplateService {

    List<MappingRuleTemplateVO> list(MappingRuleTemplateQuery query);

    MappingRuleTemplateVO getById(Long id);

    MappingRuleTemplateVO getByTemplateCode(String templateCode);

    boolean save(MappingRuleTemplateSaveDTO dto);

    boolean updateById(MappingRuleTemplateUpdateDTO dto);

    boolean updateStatus(Long id, Boolean status);
}
