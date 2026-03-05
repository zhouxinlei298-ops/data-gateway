package org.apollo.open.docking.client;

import com.github.lianjiatech.retrofit.spring.boot.core.RetrofitClient;
import com.github.lianjiatech.retrofit.spring.boot.log.LogLevel;
import com.github.lianjiatech.retrofit.spring.boot.log.LogStrategy;
import com.github.lianjiatech.retrofit.spring.boot.log.Logging;
import org.apollo.open.docking.entity.*;
import org.springframework.stereotype.Component;
import retrofit2.http.*;

import java.util.List;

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
     * @return DR<String>
     */
    @POST(value = "/openapi/pushData")
    DR<String> pushData(@Header(value = "appId") String appId, @Body OpenApiBasicRequest request);

    /**
     * 第三方推送数据到数据集成平台的接口V2
     *
     * @param request 推送数据
     * @return DR<String>
     */
    @POST(value = "/openapi/V2/pushData")
    DR<String> pushDataV2(@Header(value = "appId") String appId, @Body OpenApiSignRequest request);

    /**
     * 发送验证码
     *
     * @param mobile  手机号
     * @param smsType 短信类型
     * @return DR<String>
     */
    @GET(value = "/sms/sendVerificationCode")
    DR<String> sendVerificationCode(@Query(value = "mobile") String mobile,
                                    @Query(value = "smsType") String smsType);

    /**
     * 发送短信
     *
     * @param request 短信模版请求对象
     * @return DR<SmsRecordResponse>
     */
    @POST(value = "/sms/sendMessage")
    DR<SmsRecordResponse> sendMessage(@Body SmsSendRequest request);

    /**
     * 批量发送短信
     *
     * @param batchRequest 批量发送短信请求对象
     * @return DR<List < SmsRecordResponse>>
     */
    @POST(value = "/sms/sendBatchMessage")
    DR<List<SmsRecordResponse>> sendBatchMessage(@Body SmsSendBatchRequest batchRequest);
}
