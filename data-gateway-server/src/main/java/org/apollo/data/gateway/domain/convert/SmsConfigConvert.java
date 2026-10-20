package org.apollo.data.gateway.domain.convert;

import java.util.List;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.system.SmsConfigDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsConfigSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsConfigUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.SmsConfigVO;
import org.apollo.data.gateway.infrastructure.entity.system.SmsConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

/**
 * <p>
 * 短信配置 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 11:46:37
 * @see org.apollo.data.gateway.infrastructure.entity.system.SmsConfig
 */
@Mapper
public interface SmsConfigConvert {

    SmsConfigConvert INSTANCE = Mappers.getMapper(SmsConfigConvert.class);

    /**
     * smsConfigDto转换为SmsConfig
     *
     * @param smsConfigDto 短信配置DTO对象
     * @return 转换后的SmsConfig 对象
     */
    SmsConfig convertSmsConfig(SmsConfigDTO smsConfigDto);

    /**
     * smsConfigSaveDto转换为SmsConfig
     *
     * @param smsConfigSaveDto 短信配置保存对象
     * @return 转换后的SmsConfig 对象
     */
    SmsConfig convertSmsConfig(SmsConfigSaveDTO smsConfigSaveDto);

    /**
     * smsConfigUpdateDto转换为SmsConfig
     *
     * @param smsConfigUpdateDto 短信配置更新对象
     * @return 转换后的SmsConfig 对象
     */
    SmsConfig convertSmsConfig(SmsConfigUpdateDTO smsConfigUpdateDto);

    /**
     * SmsConfig转换为SmsConfigVO
     *
     * @param smsConfig 短信配置DTO对象
     * @return 转换后的SmsConfigVO 对象
     */
    @Mapping(target = "accessKeySecretMasked",
            expression = "java(org.apollo.data.gateway.domain.service.application.ApplicationSignatureSecretMasker.mask(smsConfig.getAccessKeySecret()))")
    @Mapping(target = "accessKeyConfigured",
            expression = "java(org.apache.commons.lang3.StringUtils.isNotBlank(smsConfig.getAccessKeySecret()))")
    SmsConfigVO convertSmsConfigVo(SmsConfig smsConfig);

    /**
     * smsConfig列表转换为SmsConfigVO列表
     *
     * @param smsConfigList 短信配置列表
     * @return 转换后的List<SmsConfigVO> 对象
     */
    List<SmsConfigVO> convertSmsConfigVoList(List<SmsConfig> smsConfigList);

    /**
     * 短信配置分页对象转换为SmsConfigVO分页对象
     *
     * @param smsConfigPage 短信配置分页对象
     * @return 转换后的Page<SmsConfigVO> 对象
     */
    Page<SmsConfigVO> convertSmsConfigVoPage(Page<SmsConfig> smsConfigPage);

}
