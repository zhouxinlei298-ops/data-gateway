package org.apollo.data.gateway.infrastructure.framework.datasource;

import org.junit.jupiter.api.Test;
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
}
