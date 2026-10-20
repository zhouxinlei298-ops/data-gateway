package org.apollo.data.gateway.application.service.system;

import java.util.List;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.system.SmsConfigDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsConfigSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsConfigUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.SmsConfigVO;
import org.apollo.data.gateway.infrastructure.entity.system.SmsConfig;

/**
 * <p>
 * 短信配置 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 11:46:37
 * @see org.apollo.data.gateway.infrastructure.entity.system.SmsConfig
 */
public interface SmsConfigService {

    /**
     * 短信配置分页条件查询
     *
     * @param page 分页入参
     * @param smsConfigDto 短信配置DTO分页查询对象
     * @return 匹配条件的分页查询结果
     */
    Page<SmsConfigVO> page(Page<SmsConfig> page, SmsConfigDTO smsConfigDto);

    /**
     * 短信配置集合条件查询
     *
     * @param smsConfigDto 短信配置DTO查询对象
     * @return 匹配条件的记录列表
     */
    List<SmsConfigVO> list(SmsConfigDTO smsConfigDto);

    /**
     * 根据id查询短信配置
     *
     * @param id 记录标识
     * @return 短信配置详情，不包含明文 Secret
     */
    SmsConfigVO getById(Long id);

    /**
     * 新增短信配置
     *
     * @param smsConfigSaveDto 短信配置新增DTO
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    boolean save(SmsConfigSaveDTO smsConfigSaveDto);

    /**
     * 修改短信配置
     *
     * @param smsConfigUpdateDto 短信配置修改DTO
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    boolean updateById(SmsConfigUpdateDTO smsConfigUpdateDto);

    /**
     * 根据id删除短信配置
     *
     * @param id 记录标识
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    boolean deleteById(Long id);

}
