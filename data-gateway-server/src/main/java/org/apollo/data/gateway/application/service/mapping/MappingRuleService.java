package org.apollo.data.gateway.application.service.mapping;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleVO;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;

import java.util.List;

/**
 * 映射通用规则服务。
 */
public interface MappingRuleService {

    Page<MappingRuleVO> page(Page<MappingRule> page, MappingRuleDTO dto);

    List<MappingRuleVO> list(MappingRuleDTO dto);

    MappingRuleVO getById(Long id);

    boolean save(MappingRuleSaveDTO dto);

    boolean updateById(MappingRuleUpdateDTO dto);

    boolean deleteById(Long id);
}
