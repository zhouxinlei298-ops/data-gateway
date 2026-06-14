package org.apollo.data.gateway.application.service.mapping;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleTemplateQuery;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleTemplateSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleTemplateUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingModeVO;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleSkeletonVO;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleTemplateVO;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRuleTemplate;

import java.util.List;

/**
 * 映射规则模板服务。
 */
public interface MappingRuleTemplateService {

    Page<MappingRuleTemplateVO> page(Page<MappingRuleTemplate> page, MappingRuleTemplateQuery query);

    List<MappingRuleTemplateVO> list(MappingRuleTemplateQuery query);

    MappingRuleTemplateVO getById(Long id);

    MappingRuleTemplateVO getByTemplateCode(String templateCode);

    List<MappingRuleSkeletonVO> listSkeletons();

    List<MappingModeVO> listMappingModes();

    boolean save(MappingRuleTemplateSaveDTO dto);

    boolean updateById(MappingRuleTemplateUpdateDTO dto);

    boolean updateStatus(Long id, Boolean status);
}
