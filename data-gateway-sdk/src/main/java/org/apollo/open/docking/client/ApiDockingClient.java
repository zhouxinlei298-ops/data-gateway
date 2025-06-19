package org.apollo.open.docking.client;

import com.github.lianjiatech.retrofit.spring.boot.core.RetrofitClient;
import com.github.lianjiatech.retrofit.spring.boot.log.LogLevel;
import com.github.lianjiatech.retrofit.spring.boot.log.LogStrategy;
import com.github.lianjiatech.retrofit.spring.boot.log.Logging;
import org.apollo.open.docking.entity.DR;
import org.apollo.open.docking.entity.OpenApiBasicRequest;
import org.apollo.open.docking.entity.OpenApiSignRequest;
import org.springframework.stereotype.Component;
import retrofit2.http.*;

/**
 * description: 对接平台客户端
 *
 * @author zhouxinlei
 * @since 2023-11-30 14:16:01
 */
@Component
@RetrofitClient(baseUrl = "${platform.url}", callTimeoutMs = 15000)
@Logging(logLevel = LogLevel.INFO, logStrategy = LogStrategy.BODY)
public interface ApiDockingClient {

    /**
     * 第三方推送数据到数据集成平台的接口
     *
     * @param request 推送数据
     * @return ApiResult<String>
     */
    @POST(value = "/openapi/pushData")
    DR<String> pushData(@Header(value = "appId") String appId, @Body OpenApiBasicRequest request);

    /**
     * 第三方推送数据到数据集成平台的接口V2
     *
     * @param request 推送数据
     * @return ApiResult<String>
     */
    @POST(value = "/openapi/V2/pushData")
    DR<String> pushDataV2(@Header(value = "appId") String appId, @Body OpenApiSignRequest request);

    /**
     * 发送验证码
     *
     * @param mobile  手机号
     * @param smsType 短信类型
     * @return ApiResult<String>
     */
    @GET(value = "/sms/sendVerificationCode")
    DR<String> sendVerificationCode(@Query(value = "mobile") String mobile,
                                   @Query(value = "smsType") String smsType);
}
