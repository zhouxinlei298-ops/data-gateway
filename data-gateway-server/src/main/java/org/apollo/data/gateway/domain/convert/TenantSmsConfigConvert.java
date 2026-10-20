package org.apollo.data.gateway.domain.convert;

import java.util.List;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.system.TenantSmsConfigDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantSmsConfigSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantSmsConfigUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.TenantSmsConfigVO;
import org.apollo.data.gateway.infrastructure.entity.system.TenantSmsConfig;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p>
 * 租户短信配置挂载 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 11:46:37
 * @see org.apollo.data.gateway.infrastructure.entity.system.TenantSmsConfig
 */
@Mapper
public interface TenantSmsConfigConvert {

    TenantSmsConfigConvert INSTANCE = Mappers.getMapper(TenantSmsConfigConvert.class);

    /**
     * tenantSmsConfigDto转换为TenantSmsConfig
     *
     * @param tenantSmsConfigDto 租户短信配置挂载DTO对象
     * @return 转换后的TenantSmsConfig 对象
     */
    TenantSmsConfig convertTenantSmsConfig(TenantSmsConfigDTO tenantSmsConfigDto);

    /**
     * tenantSmsConfigSaveDto转换为TenantSmsConfig
     *
     * @param tenantSmsConfigSaveDto 租户短信配置挂载保存对象
     * @return 转换后的TenantSmsConfig 对象
     */
    TenantSmsConfig convertTenantSmsConfig(TenantSmsConfigSaveDTO tenantSmsConfigSaveDto);

    /**
     * tenantSmsConfigUpdateDto转换为TenantSmsConfig
     *
     * @param tenantSmsConfigUpdateDto 租户短信配置挂载更新对象
     * @return 转换后的TenantSmsConfig 对象
     */
    TenantSmsConfig convertTenantSmsConfig(TenantSmsConfigUpdateDTO tenantSmsConfigUpdateDto);

    /**
     * TenantSmsConfig转换为TenantSmsConfigVO
     *
     * @param tenantSmsConfig 租户短信配置挂载DTO对象
     * @return 转换后的TenantSmsConfigVO 对象
     */
    TenantSmsConfigVO convertTenantSmsConfigVo(TenantSmsConfig tenantSmsConfig);

    /**
     * tenantSmsConfig列表转换为TenantSmsConfigVO列表
     *
     * @param tenantSmsConfigList 租户短信配置挂载列表
     * @return 转换后的List<TenantSmsConfigVO> 对象
     */
    List<TenantSmsConfigVO> convertTenantSmsConfigVoList(List<TenantSmsConfig> tenantSmsConfigList);

    /**
     * 租户短信配置挂载分页对象转换为TenantSmsConfigVO分页对象
     *
     * @param tenantSmsConfigPage 租户短信配置挂载分页对象
     * @return 转换后的Page<TenantSmsConfigVO> 对象
     */
    Page<TenantSmsConfigVO> convertTenantSmsConfigVoPage(Page<TenantSmsConfig> tenantSmsConfigPage);

}
