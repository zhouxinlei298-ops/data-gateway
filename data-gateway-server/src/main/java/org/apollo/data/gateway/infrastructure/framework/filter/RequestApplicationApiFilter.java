package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.context.ReactorRequestContextHolder;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.gateway.common.entity.ApplicationData;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * description: 请求应用过滤器
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Component
public class RequestApplicationApiFilter implements ApiFilter, Ordered {

    @Autowired
    private ApplicationRepository applicationRepository;
    @Autowired
    private ApiRepository apiRepository;

    @Override
    public Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        return ApiFilterExecutionSupport.callBlocking(() -> {
            // 获取并验证应用ID
            RequestDataParam requestDataParam = exchange.getRequestDataParam();
            ArgumentAssert.notNull(requestDataParam, "请求参数不能为空");

            String appId = requestDataParam.getAppId();
            ArgumentAssert.notEmpty(appId, "应用ID不存在");

            // 获取并验证应用信息
            ApplicationData applicationData = applicationRepository.getApplicationDataByAppId(appId);
            ArgumentAssert.notNull(applicationData, "应用信息不存在，appId: {}", appId);
            RequestLocalContextHolder.setTenantId(applicationData.getTenantId());

            // 获取并验证接口信息
            String modelCode = requestDataParam.getCode();
            ArgumentAssert.notEmpty(modelCode, "API模型编码不存在");

            Api api = apiRepository.getApiByModelCode(appId, modelCode);
            ArgumentAssert.notNull(api, "API接口信息不存在，appId: {}, code: {}", appId, modelCode);
            ArgumentAssert.isTrue(api.getStatus(), "抱歉，该功能暂时还不能使用。请联系管理员了解详情，谢谢！");
            // 构建并存储应用API数据
            ApplicationAPIData applicationApiData = new ApplicationAPIData();
            applicationApiData.setApplicationData(applicationData);
            applicationApiData.setApi(api);

            exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA, applicationApiData);

            return RequestLocalContextHolder.getLocalMap();
        }).flatMap(localMap -> chain.filter(exchange)
                .contextWrite(context -> ReactorRequestContextHolder.withContextMap(context, (Map<String, Object>) localMap)));
    }

    @Override
    public int getOrder() {
        return SortedApiEnum.REQUEST_APPLICATION_FILTER.getOrder();
    }
}
