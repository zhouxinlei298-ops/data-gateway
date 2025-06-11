package org.apollo.data.gateway.domain.service.openapi;

import org.apollo.data.gateway.application.service.openapi.RequestAPIService;
import org.apollo.data.gateway.domain.model.dto.openapi.OpenApiDataSignRequest;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.handler.FilteringWebDataHandler;
import org.apollo.data.gateway.infrastructure.framework.web.DefaultServerWebDataExchange;
import org.apollo.data.gateway.infrastructure.framework.web.ServerWebDataExchange;
import org.phoenix.core.base.result.R;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * description: RequestAPI 服务实现类
 *
 * @author zhouxinlei
 * @since 2025-06-09 14:22:14
 */
@Service
public class RequestAPIServiceImpl implements RequestAPIService {

    @Autowired
    private ApplicationRepository applicationRepository;
    @Autowired
    private FilteringWebDataHandler filteringWebDataHandler;

    @Override
    public R<String> transformRequest(String appId,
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
        ServerWebDataExchange exchange = new DefaultServerWebDataExchange(requestDataParam, request, response);
        filteringWebDataHandler.handle(exchange);
        return null;
    }
}
