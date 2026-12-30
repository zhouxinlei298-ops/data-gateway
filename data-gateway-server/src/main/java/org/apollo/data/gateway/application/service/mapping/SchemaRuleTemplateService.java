package org.apollo.data.gateway.application.service.mapping;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleSwitchDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleTemplateDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleTemplatePreviewDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleTemplateSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleTemplateUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.SchemaRulePreviewVO;
import org.apollo.data.gateway.domain.model.vo.mapping.SchemaRuleReferencesVO;
import org.apollo.data.gateway.domain.model.vo.mapping.SchemaRuleSwitchPreviewVO;
import org.apollo.data.gateway.domain.model.vo.mapping.SchemaRuleTemplateVO;
import org.apollo.data.gateway.infrastructure.entity.mapping.SchemaRuleTemplate;
import org.apollo.data.gateway.infrastructure.framework.resolver.skeleton.SchemaRuleSkeletonVO;

import java.util.List;

/**
 * 结构规则模板管理服务。模板为全局配置，不按租户隔离。
 *
 * @author zhouxinlei
 * @since 2026-12-30
 */
public interface SchemaRuleTemplateService {

    Page<SchemaRuleTemplateVO> page(Page<SchemaRuleTemplate> page, SchemaRuleTemplateDTO query);

    List<SchemaRuleTemplateVO> list(SchemaRuleTemplateDTO query);

    SchemaRuleTemplateVO getById(Long id);

    SchemaRuleTemplateVO getByTemplateCode(String templateCode);

    /**
     * @return 全部模板类型及其配置项界面规格
     */
    List<SchemaRuleSkeletonVO> listSkeletons();

    /**
     * @param dto 槽位取值或占用检查入参
     * @return 渲染结果与校验结论，不落库
     */
    SchemaRulePreviewVO preview(SchemaRuleTemplatePreviewDTO dto);

    boolean save(SchemaRuleTemplateSaveDTO dto);

    boolean updateById(SchemaRuleTemplateUpdateDTO dto);

    /**
     * @param id     模板主键
     * @param status 目标状态
     * @return 是否更新成功
     */
    boolean updateStatus(Long id, Boolean status);

    /**
     * @param templateCode 模板编码
     * @return 引用清单与数量
     */
    SchemaRuleReferencesVO references(String templateCode);

    /**
     * @param dto 源与目标模板编码
     * @return 切换影响预览
     */
    SchemaRuleSwitchPreviewVO switchPreview(SchemaRuleSwitchDTO dto);

    /**
     * @param dto 源与目标模板编码
     * @return 是否切换成功
     */
    boolean switchReferences(SchemaRuleSwitchDTO dto);
}
