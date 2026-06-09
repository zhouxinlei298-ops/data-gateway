package org.apollo.data.gateway.infrastructure.framework.datasource;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class HttpRpcExecutorTest {

    @Test
    void appendQueryParamsEncodesValuesOnlyOnce() {
        HttpRpcExecutor executor = new HttpRpcExecutor(mock(), mock());

        String uri = ReflectionTestUtils.invokeMethod(executor, "appendQueryParams",
                "https://target.example/search",
                Map.of(
                        "name", "张三",
                        "keyword", "a b",
                        "encoded", "a%20b"
                ));

        assertThat(uri)
                .contains("name=%E5%BC%A0%E4%B8%89")
                .contains("keyword=a%20b")
                .contains("encoded=a%20b")
                .doesNotContain("%25");
    }

    @Test
    void buildFallbackLogMessageIncludesRequestContextAndThrowableSummary() {
        String message = HttpRpcExecutor.buildFallbackLogMessage(
                "target-app",
                HttpMethod.POST,
                "https://target.example/users",
                "target-app:POST",
                new IllegalStateException("connection timeout"));

        assertThat(message)
                .contains("target-app")
                .contains("POST")
                .contains("https://target.example/users")
                .contains("target-app:POST")
                .contains("IllegalStateException")
                .contains("connection timeout");
    }
}
