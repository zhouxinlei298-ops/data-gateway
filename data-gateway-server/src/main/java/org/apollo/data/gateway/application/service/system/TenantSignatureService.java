package org.apollo.data.gateway.application.service.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;
import org.apollo.data.gateway.domain.model.dto.system.TenantSignatureDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantSignatureSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantSignatureUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.TenantSignatureVO;
import org.apollo.data.gateway.infrastructure.entity.system.TenantSignature;

/**
 * 租户签名管理服务。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
public interface TenantSignatureService {

    /**
     * 分页查询租户签名。
     *
     * @param page 分页入参
     * @param dto  查询条件
     * @return 租户签名分页
     */
    Page<TenantSignatureVO> page(Page<TenantSignature> page, TenantSignatureDTO dto);

    /**
     * 查询租户签名列表。
     *
     * @param dto 查询条件
     * @return 租户签名列表
     */
    List<TenantSignatureVO> list(TenantSignatureDTO dto);

    /**
     * 查询租户签名详情。
     *
     * @param id 主键ID
     * @return 租户签名详情
     */
    TenantSignatureVO getById(Long id);

    /**
     * 新增租户签名；存在逻辑删除记录时恢复原行。
     *
     * @param dto 保存对象
     * @return 是否成功
     */
    boolean save(TenantSignatureSaveDTO dto);

    /**
     * 更新租户签名。
     *
     * @param dto 更新对象
     * @return 是否成功
     */
    boolean updateById(TenantSignatureUpdateDTO dto);

    /**
     * 删除租户签名。
     *
     * @param id 主键ID
     * @return 是否成功
     */
    boolean deleteById(Long id);
}
