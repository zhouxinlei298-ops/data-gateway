package org.apollo.data.gateway.domain.convert.system;

import org.apollo.data.gateway.domain.model.dto.system.TenantSignatureDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantSignatureSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantSignatureUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.TenantSignatureVO;
import org.apollo.data.gateway.infrastructure.entity.system.TenantSignature;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * 租户签名转换类。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
@Mapper
public interface TenantSignatureConvert {

    TenantSignatureConvert INSTANCE = Mappers.getMapper(TenantSignatureConvert.class);

    /**
     * 查询对象转实体。
     *
     * @param dto 查询对象
     * @return 租户签名实体
     */
    TenantSignature convertTenantSignature(TenantSignatureDTO dto);

    /**
     * 保存对象转实体。
     *
     * @param dto 保存对象
     * @return 租户签名实体
     */
    TenantSignature convertTenantSignature(TenantSignatureSaveDTO dto);

    /**
     * 更新对象转实体。
     *
     * @param dto 更新对象
     * @return 租户签名实体
     */
    TenantSignature convertTenantSignature(TenantSignatureUpdateDTO dto);

    /**
     * 实体转展示对象，输出只含密钥掩码。
     *
     * @param entity 租户签名实体
     * @return 租户签名展示对象
     */
    TenantSignatureVO convertTenantSignatureVo(TenantSignature entity);
}
