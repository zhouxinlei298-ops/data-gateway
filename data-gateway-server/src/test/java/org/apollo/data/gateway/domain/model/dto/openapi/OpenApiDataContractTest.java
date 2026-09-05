package org.apollo.data.gateway.domain.model.dto.openapi;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.interfaces.controller.openapi.DataController;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class OpenApiDataContractTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void v3BodyContainsOnlyBusinessFieldsAndIgnoresLegacySignatureFields() throws Exception {
        OpenApiDataRequest request = new OpenApiDataRequest()
                .setCode("xe_push_enterprise")
                .setParam("{\"name\":\"中文 value\"}");

        String json = objectMapper.writeValueAsString(request);
        OpenApiDataRequest decoded = objectMapper.readValue(
                "{\"code\":\"code\",\"param\":\"param\",\"timestamp\":\"1\",\"nonce\":\"n\",\"sign\":\"s\"}",
                OpenApiDataRequest.class);

        assertThat(json).isEqualTo("{\"code\":\"xe_push_enterprise\",\"param\":\"{\\\"name\\\":\\\"中文 value\\\"}\"}");
        assertThat(decoded.getCode()).isEqualTo("code");
        assertThat(decoded.getParam()).isEqualTo("param");
        assertThat(fieldNames(OpenApiDataRequest.class)).containsOnly("serialVersionUID", "code", "param");
        assertThat(fieldNames(RequestDataParam.class))
                .doesNotContain("timestamp", "nonce", "sign");
    }

    @Test
    void dataControllerExposesV3PushDataEndpoint() throws NoSuchMethodException {
        Class<?>[] parameterTypes = DataController.class.getMethod(
                "pushDataV3",
                String.class,
                OpenApiDataRequest.class,
                jakarta.servlet.http.HttpServletRequest.class,
                jakarta.servlet.http.HttpServletResponse.class).getParameterTypes();

        assertThat(parameterTypes[1]).isEqualTo(OpenApiDataRequest.class);
    }

    private Set<String> fieldNames(Class<?> type) {
        return Arrays.stream(type.getDeclaredFields())
                .map(Field::getName)
                .collect(Collectors.toSet());
    }
}
