package org.apollo.data.gateway.domain.convert;

import org.apollo.data.gateway.infrastructure.entity.mapping.SchemaRuleTemplate;
import org.apollo.data.gateway.domain.model.vo.mapping.SchemaRuleTemplateVO;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleTemplateSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleTemplateUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleTemplateDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import java.util.List;

/**
 * <p>
 * 结构规则模板 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-12-30 15:15:27
 */
@Mapper
public interface SchemaRuleTemplateConvert {

    SchemaRuleTemplateConvert INSTANCE = Mappers.getMapper(SchemaRuleTemplateConvert.class);

    /**
     * schemaRuleTemplateDto转换为SchemaRuleTemplate
     *
     * @param schemaRuleTemplateDto 结构规则模板DTO对象
     * @return SchemaRuleTemplate
     */
    SchemaRuleTemplate convertSchemaRuleTemplate(SchemaRuleTemplateDTO schemaRuleTemplateDto);

    /**
     * schemaRuleTemplateSaveDto转换为SchemaRuleTemplate
     *
     * @param schemaRuleTemplateSaveDto 结构规则模板保存对象
     * @return SchemaRuleTemplate
     */
    SchemaRuleTemplate convertSchemaRuleTemplate(SchemaRuleTemplateSaveDTO schemaRuleTemplateSaveDto);

    /**
     * schemaRuleTemplateUpdateDto转换为SchemaRuleTemplate
     *
     * @param schemaRuleTemplateUpdateDto 结构规则模板更新对象
     * @return SchemaRuleTemplate
     */
    SchemaRuleTemplate convertSchemaRuleTemplate(SchemaRuleTemplateUpdateDTO schemaRuleTemplateUpdateDto);

    /**
     * SchemaRuleTemplate转换为SchemaRuleTemplateVO
     *
     * @param schemaRuleTemplate 结构规则模板DTO对象
     * @return SchemaRuleTemplateVO
     */
    SchemaRuleTemplateVO convertSchemaRuleTemplateVo(SchemaRuleTemplate schemaRuleTemplate);

    /**
     * schemaRuleTemplate列表转换为SchemaRuleTemplateVO列表
     *
     * @param schemaRuleTemplateList 结构规则模板列表
     * @return List<SchemaRuleTemplateVO>
     */
    List<SchemaRuleTemplateVO> convertSchemaRuleTemplateVoList(List<SchemaRuleTemplate> schemaRuleTemplateList);

    /**
     * 结构规则模板分页对象转换为SchemaRuleTemplateVO分页对象
     *
     * @param schemaRuleTemplatePage 结构规则模板分页对象
     * @return Page<SchemaRuleTemplateVO>
     */
    Page<SchemaRuleTemplateVO> convertSchemaRuleTemplateVoPage(Page<SchemaRuleTemplate> schemaRuleTemplatePage);
}
