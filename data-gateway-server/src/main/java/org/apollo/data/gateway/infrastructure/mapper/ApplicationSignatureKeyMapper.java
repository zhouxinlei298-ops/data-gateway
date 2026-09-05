package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignatureKey;

/**
 * <p>
 * 应用签名密钥 Mapper 接口
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-09-05 15:21:45
 */
@Mapper
public interface ApplicationSignatureKeyMapper extends BaseMapper<ApplicationSignatureKey> {

}
