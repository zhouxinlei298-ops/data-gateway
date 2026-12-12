package org.apollo.data.gateway.domain.service.openapi;

import cn.hutool.core.convert.Convert;
import com.github.sparkzxl.core.base.result.R;
import com.github.sparkzxl.core.json.JsonUtils;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.apollo.data.gateway.application.service.openapi.RequestAPIService;
import org.apollo.data.gateway.domain.model.dto.openapi.OpenApiDataRequest;
import org.apollo.data.gateway.infrastructure.framework.context.ReactorRequestContextHolder;
import org.apollo.gateway.common.constant.GatewaySignatureConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.handler.ApiDataHandler;
import org.apollo.data.gateway.infrastructure.framework.web.DefaultServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.utils.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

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
    public Mono<R> transformRequest(String appId,
                                    OpenApiDataRequest dataRequest,
                                    ServerHttpRequest request,
                                    ServerHttpResponse response) {
        return Mono.defer(() -> {
            // 参数校验
            ArgumentAssert.notEmpty(appId, "应用ID不能为空");
            ArgumentAssert.notEmpty(dataRequest.getCode(), "接口编码不能为空");
            ArgumentAssert.notEmpty(dataRequest.getParam(), "请求数据不能为空");

            // 设置请求参数
            RequestDataParam requestDataParam = new RequestDataParam()
                    .setAppId(appId)
                    .setCode(dataRequest.getCode())
                    .setParam(dataRequest.getParam());
            ServerApiDataExchange exchange = new DefaultServerApiDataExchange(
                    requestDataParam,
                    request,
                    response);

            // 桥接 CachingRequestBodyFilter 缓存的原始 body 到 exchange 属性：
            // V3 验签（RequestSignatureVerifyExecutor）从 exchange.getAttributes() 读取，
            // 与 SmsRequestSignatureVerifyFilter 的桥接语义完全一致；attribute 不存在时（非 V3 路径）零影响。
            Object rawRequestBody = request.getAttributes().get(GatewaySignatureConstant.GATEWAY_RAW_REQUEST_BODY);
            if (rawRequestBody != null) {
                exchange.getAttributes().put(GatewaySignatureConstant.GATEWAY_RAW_REQUEST_BODY, rawRequestBody);
            }

            return apiDataHandler.handle(exchange)
                    .map(this::processResultData)
                    .map(this::buildSuccessResponse)
                    .defaultIfEmpty(buildSuccessResponse(null))
                    .contextWrite(ReactorRequestContextHolder::withThreadLocal);
        });
    }

    /**
     * 处理任务结果数据
     *
     * @param handleResult 处理结果
     * @return Object
     */
    private Object processResultData(Object handleResult) {
        if (handleResult == null) {
            return null;
        }
        // 处理列表结果
        if (handleResult instanceof List<?> list) {
            return list.size() == 1 ? list.getFirst() : list;
        }
        // 直接返回非列表结果
        return handleResult;
    }

    /**
     * 返回成功结果
     *
     * @param resultData 任务结果
     * @return R
     */
    private R buildSuccessResponse(Object resultData) {
        if (resultData == null) {
            return R.success();
        }

        // 根据结果类型返回不同格式
        if (ObjectUtils.isPrimitiveWrapperOrString(resultData)) {
            return R.success(Convert.toStr(resultData));
        } else {
            return R.success(JsonUtils.getJson().toJson(resultData));
        }
    }

}
