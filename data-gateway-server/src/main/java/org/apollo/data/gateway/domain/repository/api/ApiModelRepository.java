package org.apollo.data.gateway.domain.repository.api;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.api.ApiModelInfo;

/**
 * <p>
 * API模型 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface ApiModelRepository extends IService<ApiModelInfo> {

    /**
     * 根据编码查询API模型
     *
     * @param type      类型
     * @param modelCode 编码
     * @return ApiModelInfo
     */
    ApiModelInfo getByCode(String type, String modelCode);
}
