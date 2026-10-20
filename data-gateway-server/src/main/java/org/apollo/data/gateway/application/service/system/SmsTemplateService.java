package org.apollo.data.gateway.application.service.system;

import java.util.List;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.system.SmsTemplateDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsTemplateSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsTemplateUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.SmsTemplateVO;
import org.apollo.data.gateway.infrastructure.entity.system.SmsTemplate;

/**
 * <p>
 * 短信模板配置 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 11:46:37
 * @see org.apollo.data.gateway.infrastructure.entity.system.SmsTemplate
 */
public interface SmsTemplateService {

    /**
     * 短信模板配置分页条件查询
     *
     * @param page 分页入参
     * @param smsTemplateDto 短信模板配置DTO分页查询对象
     * @return 匹配条件的分页查询结果
     */
    Page<SmsTemplateVO> page(Page<SmsTemplate> page, SmsTemplateDTO smsTemplateDto);

    /**
     * 短信模板配置集合条件查询
     *
     * @param smsTemplateDto 短信模板配置DTO查询对象
     * @return 匹配条件的记录列表
     */
    List<SmsTemplateVO> list(SmsTemplateDTO smsTemplateDto);

    /**
     * 根据id查询短信模板配置
     *
     * @param id 记录标识
     * @return 匹配条件的短信模板配置
     */
    SmsTemplateVO getById(Long id);

    /**
     * 新增短信模板配置
     *
     * @param smsTemplateSaveDto 短信模板配置新增DTO
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    boolean save(SmsTemplateSaveDTO smsTemplateSaveDto);

    /**
     * 修改短信模板配置
     *
     * @param smsTemplateUpdateDto 短信模板配置修改DTO
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    boolean updateById(SmsTemplateUpdateDTO smsTemplateUpdateDto);

    /**
     * 根据id删除短信模板配置
     *
     * @param id 记录标识
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    boolean deleteById(Long id);

}
