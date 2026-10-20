package org.apollo.data.gateway.domain.convert;

import java.util.List;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.system.SmsTemplateDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsTemplateSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsTemplateUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.SmsTemplateVO;
import org.apollo.data.gateway.infrastructure.entity.system.SmsTemplate;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p>
 * 短信模板配置 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 11:46:37
 * @see org.apollo.data.gateway.infrastructure.entity.system.SmsTemplate
 */
@Mapper
public interface SmsTemplateConvert {

    SmsTemplateConvert INSTANCE = Mappers.getMapper(SmsTemplateConvert.class);

    /**
     * smsTemplateDto转换为SmsTemplate
     *
     * @param smsTemplateDto 短信模板配置DTO对象
     * @return 转换后的SmsTemplate 对象
     */
    SmsTemplate convertSmsTemplate(SmsTemplateDTO smsTemplateDto);

    /**
     * smsTemplateSaveDto转换为SmsTemplate
     *
     * @param smsTemplateSaveDto 短信模板配置保存对象
     * @return 转换后的SmsTemplate 对象
     */
    SmsTemplate convertSmsTemplate(SmsTemplateSaveDTO smsTemplateSaveDto);

    /**
     * smsTemplateUpdateDto转换为SmsTemplate
     *
     * @param smsTemplateUpdateDto 短信模板配置更新对象
     * @return 转换后的SmsTemplate 对象
     */
    SmsTemplate convertSmsTemplate(SmsTemplateUpdateDTO smsTemplateUpdateDto);

    /**
     * SmsTemplate转换为SmsTemplateVO
     *
     * @param smsTemplate 短信模板配置DTO对象
     * @return 转换后的SmsTemplateVO 对象
     */
    SmsTemplateVO convertSmsTemplateVo(SmsTemplate smsTemplate);

    /**
     * smsTemplate列表转换为SmsTemplateVO列表
     *
     * @param smsTemplateList 短信模板配置列表
     * @return 转换后的List<SmsTemplateVO> 对象
     */
    List<SmsTemplateVO> convertSmsTemplateVoList(List<SmsTemplate> smsTemplateList);

    /**
     * 短信模板配置分页对象转换为SmsTemplateVO分页对象
     *
     * @param smsTemplatePage 短信模板配置分页对象
     * @return 转换后的Page<SmsTemplateVO> 对象
     */
    Page<SmsTemplateVO> convertSmsTemplateVoPage(Page<SmsTemplate> smsTemplatePage);

}
