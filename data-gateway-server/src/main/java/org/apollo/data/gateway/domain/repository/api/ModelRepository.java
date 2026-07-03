package org.apollo.data.gateway.domain.repository.api;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.api.Model;

/**
 * <p>
 * 模型 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface ModelRepository extends IService<Model> {

    /**
     * 根据编码查询模型
     *
     * @param type      类型
     * @param modelCode 编码
     * @return ApiModelInfo
     */
    Model getByCode(String type, String modelCode);
}
