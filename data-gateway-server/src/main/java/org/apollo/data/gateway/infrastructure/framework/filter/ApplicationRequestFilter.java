package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRequestSchemaRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestSchema;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationData;
import org.apollo.data.gateway.infrastructure.framework.chain.RequestFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.web.ServerWebDataExchange;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

/**
 * description: 应用请求过滤器
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Component
public class ApplicationRequestFilter implements RequestFilter, Ordered {

    @Autowired
    private ApplicationRepository applicationRepository;
    @Autowired
    private ApiRepository apiRepository;
    @Autowired
    private ApiRequestSchemaRepository apiRequestSchemaRepository;

    @Override
    public Object filter(ServerWebDataExchange exchange, RequestFilterChain chain) {
        RequestDataParam requestDataParam = exchange.getRequestDataParam();
        String appId = requestDataParam.getAppId();
        ArgumentAssert.notNull(requestDataParam, "应用ID不存在");
        ApplicationData applicationData = applicationRepository.getByAppId(appId);
        ArgumentAssert.notNull(applicationData, "应用信息不存在");
        String code = requestDataParam.getCode();
        Api api = apiRepository.getApiByModelCode(appId, code);
        ArgumentAssert.notNull(api, "接口信息不存在");
        ApplicationAPIData applicationApiData = new ApplicationAPIData();
        applicationApiData.setApplicationData(applicationData);
        applicationApiData.setApi(api);
        ApiRequestSchema apiRequestSchema = apiRequestSchemaRepository.getByApiId(api.getId());
        applicationApiData.setSchema(apiRequestSchema);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA, applicationApiData);
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return Integer.MIN_VALUE;
    }
}
