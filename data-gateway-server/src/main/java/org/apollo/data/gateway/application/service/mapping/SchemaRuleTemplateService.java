package org.apollo.data.gateway.application.service.mapping;

import org.apollo.data.gateway.infrastructure.entity.mapping.SchemaRuleTemplate;
import org.apollo.data.gateway.domain.model.vo.mapping.SchemaRuleTemplateVO;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleTemplateDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;

/**
 * <p>
 * 结构规则模板 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-12-30 15:15:27
 */
public interface SchemaRuleTemplateService {


    /**
    * 结构规则模板分页条件查询
    * @param page 分页入参
    * @param schemaRuleTemplateDto: 结构规则模板DTO分页查询对象
    * @return Page<SchemaRuleTemplateVO>
    */
    Page<SchemaRuleTemplateVO> page(Page<SchemaRuleTemplate> page, SchemaRuleTemplateDTO schemaRuleTemplateDto);


    /**
     * 结构规则模板集合条件查询
     * @param schemaRuleTemplateDto: 结构规则模板DTO查询对象
     * @return List<SchemaRuleTemplateVO>
     */
    List<SchemaRuleTemplateVO> list(SchemaRuleTemplateDTO schemaRuleTemplateDto);


    /**
     * 根据id查询结构规则模板
     * @param id id
     * @return SchemaRuleTemplateVO
     */
    SchemaRuleTemplateVO getById(Long id);
}
