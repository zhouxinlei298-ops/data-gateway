package org.apollo.data.gateway.infrastructure.framework.client;

import com.github.lianjiatech.retrofit.spring.boot.core.ErrorDecoder;
import com.github.lianjiatech.retrofit.spring.boot.exception.ReadResponseBodyException;
import com.github.lianjiatech.retrofit.spring.boot.exception.RetrofitException;
import com.github.lianjiatech.retrofit.spring.boot.util.RetrofitUtils;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Request;
import okhttp3.Response;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * description: 调用第三方系统接口异常处理
 *
 * @author zhouxinlei
 * @since 2025-06-17 19:30:18
 */
@Slf4j
@Component
public class HttpEndpoinyErrorDecoder implements ErrorDecoder {
    @Override
    public RuntimeException invalidRespDecode(Request request, Response response) {
        if (!response.isSuccessful()) {
            String msg = "";
            try {
                String responseBody = RetrofitUtils.readResponseBody(response);
                if (StringUtils.hasText(responseBody)) {
                    msg = responseBody;
                } else {
                    msg = response.message();
                }
            } catch (ReadResponseBodyException e) {
                msg = e.getMessage();
            } finally {
                response.close();
            }
            return new RetrofitException(msg);
        } else {
            return null;
        }

    }
}
