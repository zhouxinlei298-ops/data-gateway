package org.apollo.data.gateway.domain.model.dto.openapi;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.data.gateway.client.DataGatewayOperations;
import org.apollo.data.gateway.infrastructure.framework.constant.OpenApiPathConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.interfaces.controller.openapi.DataController;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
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
    void dataControllerExposesSignedDataExchangeViaV3PathOnly() throws NoSuchMethodException {
        Method method = DataController.class.getMethod(
                "exchangeData",
                String.class,
                OpenApiDataRequest.class,
                jakarta.servlet.http.HttpServletRequest.class,
                jakarta.servlet.http.HttpServletResponse.class);

        PostMapping mapping = method.getAnnotation(PostMapping.class);
        assertThat(mapping.value()).containsExactly(
                OpenApiPathConstant.EXCHANGE_DATA_V3_MAPPING,
                OpenApiPathConstant.EXCHANGE_DATA_V2_MAPPING,
                OpenApiPathConstant.EXCHANGE_DATA_V1_MAPPING);
    }

    /**
     * 验证服务端路由与客户端 SDK 持有的路径契约一致：三个版本入口统一命名为 exchangeData，不再暴露 pushData 路径。
     */
    @Test
    void dataControllerPathsMatchClientContract() throws NoSuchMethodException {
        RequestMapping prefix = DataController.class.getAnnotation(RequestMapping.class);
        assertThat(prefix.value()).containsExactly(OpenApiPathConstant.OPENAPI_PATH_PREFIX);

        Method method = DataController.class.getMethod(
                "exchangeData",
                String.class,
                OpenApiDataRequest.class,
                jakarta.servlet.http.HttpServletRequest.class,
                jakarta.servlet.http.HttpServletResponse.class);

        assertThat(method.getAnnotation(PostMapping.class).value())
                .containsExactly(
                        OpenApiPathConstant.EXCHANGE_DATA_V3_MAPPING,
                        OpenApiPathConstant.EXCHANGE_DATA_V2_MAPPING,
                        OpenApiPathConstant.EXCHANGE_DATA_V1_MAPPING);
        assertThat(OpenApiPathConstant.EXCHANGE_DATA_V1_PATH)
                .isEqualTo(OpenApiPathConstant.OPENAPI_PATH_PREFIX + OpenApiPathConstant.EXCHANGE_DATA_V1_MAPPING)
                .isEqualTo(DataGatewayOperations.EXCHANGE_DATA_V1_PATH);
        assertThat(OpenApiPathConstant.EXCHANGE_DATA_V2_PATH).isEqualTo(DataGatewayOperations.EXCHANGE_DATA_V2_PATH);
        assertThat(OpenApiPathConstant.EXCHANGE_DATA_V3_PATH).isEqualTo(DataGatewayOperations.EXCHANGE_DATA_V3_PATH);
        assertThat(DataGatewayOperations.EXCHANGE_DATA_V1_PATH).doesNotContain("pushData");
        assertThat(DataGatewayOperations.EXCHANGE_DATA_V1_PATH).isEqualTo("/openapi/exchangeData");
        assertThat(DataGatewayOperations.EXCHANGE_DATA_V2_PATH).isEqualTo("/openapi/V2/exchangeData");
        assertThat(DataGatewayOperations.EXCHANGE_DATA_V3_PATH).isEqualTo("/openapi/V3/exchangeData");
    }

    private Set<String> fieldNames(Class<?> type) {
        return Arrays.stream(type.getDeclaredFields())
                .map(Field::getName)
                .collect(Collectors.toSet());
    }
}
