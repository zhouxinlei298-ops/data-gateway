package org.apollo.data.gateway.infrastructure.framework.client.fallback;

import cn.hutool.core.text.StrFormatter;
import com.github.lianjiatech.retrofit.spring.boot.degrade.FallbackFactory;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.framework.client.HttpEndpointClient;
import org.phoenix.core.base.result.ExceptionErrorCode;
import org.phoenix.core.base.result.R;
import org.phoenix.core.json.JsonUtils;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * description: HttpEndpointFallback
 *
 * @author zhouxinlei
 * @since 2025-06-16 14:46:56
 */
@Slf4j
@Component
public class HttpEndpointFallback implements FallbackFactory<HttpEndpointClient> {

    @Override
    public HttpEndpointClient create(Throwable cause) {
        log.error("HttpEndpointClient 触发熔断了! {}", cause.getMessage());
        return new HttpEndpointClient() {
            @Override
            public String get(String url, Map<String, String> headers, Map<String, Object> queryMap) {
                String errMessage = StrFormatter.format("请求接口[{}]触发熔断，请联系平台方", url);
                return JsonUtils.getJson().toJson(R.failDetail(ExceptionErrorCode.SERVICE_DEGRADATION.getErrorCode(), errMessage));
            }

            @Override
            public String post(String url, Map<String, String> headers, Map<String, Object> body) {
                String errMessage = StrFormatter.format("请求接口[{}]触发熔断，请联系平台方", url);
                return JsonUtils.getJson().toJson(R.failDetail(ExceptionErrorCode.SERVICE_DEGRADATION.getErrorCode(), errMessage));
            }

            @Override
            public String put(String url, Map<String, String> headers, Map<String, Object> body) {
                String errMessage = StrFormatter.format("请求接口[{}]触发熔断，请联系平台方", url);
                return JsonUtils.getJson().toJson(R.failDetail(ExceptionErrorCode.SERVICE_DEGRADATION.getErrorCode(), errMessage));
            }

            @Override
            public String delete(String url, Map<String, String> headers, Map<String, Object> body) {
                String errMessage = StrFormatter.format("请求接口[{}]触发熔断，请联系平台方", url);
                return JsonUtils.getJson().toJson(R.failDetail(ExceptionErrorCode.SERVICE_DEGRADATION.getErrorCode(), errMessage));
            }
        };
    }
}
