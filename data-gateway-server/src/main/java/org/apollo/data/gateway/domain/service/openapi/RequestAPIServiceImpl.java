package org.apollo.data.gateway.domain.service.openapi;

import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.application.service.openapi.RequestAPIService;
import org.apollo.data.gateway.domain.model.dto.openapi.OpenApiDataSignRequest;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.handler.ApiDataHandler;
import org.apollo.data.gateway.infrastructure.framework.web.DefaultServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.phoenix.core.base.result.R;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * description: RequestAPI 服务实现类
 *
 * @author zhouxinlei
 * @since 2025-06-09 14:22:14
 */
@Service
public class RequestAPIServiceImpl implements RequestAPIService {

    @Autowired
    private ApiDataHandler apiDataHandler;

    @Override
    public R transformRequest(String appId,
                              OpenApiDataSignRequest signRequest,
                              HttpServletRequest request,
                              HttpServletResponse response) {

        RequestDataParam requestDataParam = new RequestDataParam();
        requestDataParam.setTimestamp(signRequest.getTimestamp());
        requestDataParam.setNonce(signRequest.getNonce());
        requestDataParam.setSign(signRequest.getSign());
        requestDataParam.setAppId(appId);
        requestDataParam.setCode(signRequest.getCode());
        requestDataParam.setParam(signRequest.getParam());
        ServerApiDataExchange exchange = new DefaultServerApiDataExchange(requestDataParam, request, response);
        Object handleResult = apiDataHandler.handle(exchange);

        // 处理列表类型结果
        if (handleResult instanceof List) {
            List<?> resultList = (List<?>) handleResult;
            if (CollectionUtils.isNotEmpty(resultList)) {
                return resultList.size() == 1
                        ? R.success(resultList.get(0))
                        : R.success(resultList);
            }
        }
        return handleResult != null
                ? R.success(handleResult)
                : R.success();
    }
}
