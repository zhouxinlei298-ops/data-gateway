package org.apollo.data.gateway.application.service.system;

import java.util.List;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.system.TenantSmsConfigDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantSmsConfigSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantSmsConfigUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.TenantSmsConfigVO;
import org.apollo.data.gateway.infrastructure.entity.system.TenantSmsConfig;

/**
 * <p>
 * 租户短信配置挂载 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 11:46:37
 * @see org.apollo.data.gateway.infrastructure.entity.system.TenantSmsConfig
 */
public interface TenantSmsConfigService {

    /**
     * 租户短信配置挂载分页条件查询
     *
     * @param page 分页入参
     * @param tenantSmsConfigDto 租户短信配置挂载DTO分页查询对象
     * @return 匹配条件的分页查询结果
     */
    Page<TenantSmsConfigVO> page(Page<TenantSmsConfig> page, TenantSmsConfigDTO tenantSmsConfigDto);

    /**
     * 租户短信配置挂载集合条件查询
     *
     * @param tenantSmsConfigDto 租户短信配置挂载DTO查询对象
     * @return 匹配条件的记录列表
     */
    List<TenantSmsConfigVO> list(TenantSmsConfigDTO tenantSmsConfigDto);

    /**
     * 根据id查询租户短信配置挂载
     *
     * @param id 记录标识
     * @return 匹配条件的租户短信挂载
     */
    TenantSmsConfigVO getById(Long id);

    /**
     * 新增租户短信配置挂载
     *
     * @param tenantSmsConfigSaveDto 租户短信配置挂载新增DTO
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    boolean save(TenantSmsConfigSaveDTO tenantSmsConfigSaveDto);

    /**
     * 修改租户短信配置挂载
     *
     * @param tenantSmsConfigUpdateDto 租户短信配置挂载修改DTO
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    boolean updateById(TenantSmsConfigUpdateDTO tenantSmsConfigUpdateDto);

    /**
     * 根据id删除租户短信配置挂载
     *
     * @param id 记录标识
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    boolean deleteById(Long id);

}
