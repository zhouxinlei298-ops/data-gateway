package org.apollo.data.gateway.infrastructure.framework.client;

import com.github.lianjiatech.retrofit.spring.boot.core.BaseUrlParser;
import com.github.lianjiatech.retrofit.spring.boot.core.RetrofitClient;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Objects;

/**
 * description:
 *
 * @author zhouxinlei
 * @since 2025-06-17 19:49:51
 */
@Component
@SuppressWarnings(value = "all")
public class HttpEndpointUrlParser implements BaseUrlParser {

    private final String SUFFIX = "/";
    private final String HTTP_PREFIX = "http://";

    @Override
    public String parse(RetrofitClient retrofitClient, Environment environment) {
        String baseUrl = Objects.requireNonNull(retrofitClient).baseUrl();
        if (StringUtils.hasText(baseUrl)) {
            baseUrl = environment.resolveRequiredPlaceholders(baseUrl);
            // 解析baseUrl占位符
            if (!baseUrl.endsWith(SUFFIX)) {
                baseUrl += SUFFIX;
            }
        } else {
            String serviceId = retrofitClient.serviceId();
            String path = retrofitClient.path();
            if (!path.endsWith(SUFFIX)) {
                path += SUFFIX;
            }
            baseUrl = HTTP_PREFIX + (serviceId + SUFFIX + path).replaceAll("/+", SUFFIX);
            baseUrl = environment.resolveRequiredPlaceholders(baseUrl);
        }
        return baseUrl;
    }
}
