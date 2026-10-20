package org.apollo.data.gateway.domain.repository.system;

import org.apollo.data.gateway.infrastructure.entity.system.TenantSignature;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 租户签名 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 21:22:41
 */
public interface TenantSignatureRepository extends IService<TenantSignature> {

    /**
     * 查询租户签名登记。
     *
     * @param tenantId 租户ID
     * @return 租户签名；未登记时返回 {@code null}
     */
    TenantSignature getByTenantId(String tenantId);

    /**
     * 按主键显式查询，包含逻辑删除记录。
     *
     * @param id 主键ID
     * @return 租户签名；不存在时返回 {@code null}
     */
    TenantSignature getRawById(Long id);

    /**
     * 恢复逻辑删除记录。
     *
     * @param id 主键ID
     * @return 是否成功
     */
    boolean restoreById(Long id);

    /**
     * 显式校验访问密钥唯一性。
     *
     * @param accessKeyId 访问密钥ID
     * @param excludeId   排除的主键ID
     * @return 占用数量
     */
    int countRawByAccessKeyId(String accessKeyId, Long excludeId);

    /**
     * 显式校验其他租户是否占用签名。
     *
     * @param tenantId  租户ID
     * @param excludeId 排除的主键ID
     * @return 占用数量
     */
    int countRawByTenantId(String tenantId, Long excludeId);

}
