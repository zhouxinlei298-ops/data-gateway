package org.apollo.data.gateway.application.service.openapi;

import org.apollo.data.gateway.domain.model.dto.openapi.OpenApiDataSignRequest;
import com.github.sparkzxl.core.base.result.R;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * description: RequestAPI 服务类
 *
 * @author zhouxinlei
 * @since 2025-06-09 14:20:57
 */
public interface RequestAPIService {

    /**
     * 发送请求
     *
     * @param appId       应用ID
     * @param signRequest 请求参数
     * @param request     请求
     * @param response    响应
     * @return R
     */
    R transformRequest(String appId,
                       OpenApiDataSignRequest signRequest,
                       HttpServletRequest request,
                       HttpServletResponse response);
}
