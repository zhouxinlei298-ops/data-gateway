package org.apollo.data.gateway.infrastructure.framework.client;

import com.github.lianjiatech.retrofit.spring.boot.core.RetrofitClient;
import com.github.lianjiatech.retrofit.spring.boot.log.LogLevel;
import com.github.lianjiatech.retrofit.spring.boot.log.LogStrategy;
import com.github.lianjiatech.retrofit.spring.boot.log.Logging;
import org.apollo.data.gateway.infrastructure.framework.client.fallback.HttpEndpointFallback;
import retrofit2.http.*;

import java.util.Map;

/**
 * description: HttpEndpointClient
 *
 * @author zhouxinlei
 * @since 2025-06-16 14:29:40
 */
@RetrofitClient(baseUrl = "http://127.0.0.1:8080",
        baseUrlParser = HttpEndpointUrlParser.class,
        callTimeoutMs = 15000,
        fallbackFactory = HttpEndpointFallback.class,
        errorDecoder = HttpEndpoinyErrorDecoder.class)
@Logging(logLevel = LogLevel.INFO, logStrategy = LogStrategy.HEADERS)
public interface HttpEndpointClient {

    @GET
    String get(@Url String url,
               @HeaderMap Map<String, String> headers,
               @QueryMap Map<String, Object> queryMap);

    @POST
    String post(@Url String url,
                @HeaderMap Map<String, String> headers,
                @Body Map<String, Object> body);

    @PUT
    String put(@Url String url,
               @HeaderMap Map<String, String> headers,
               @Body Map<String, Object> body);

    @DELETE
    String delete(@Url String url,
                  @HeaderMap Map<String, String> headers,
                  @Body Map<String, Object> body);

}
