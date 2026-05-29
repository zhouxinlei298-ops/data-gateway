package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.Request;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.GeneralDataSchemaDefinitionResolver;
import org.apollo.data.gateway.infrastructure.framework.web.DefaultServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RequestDataMappingApiFilterTest {

    @Test
    void filterParsesJsonObjectStringBodyEvenWhenBodyTypeIsString() {
        RequestDataMappingApiFilter filter = new RequestDataMappingApiFilter();
        ReflectionTestUtils.setField(filter, "dataSchemaDefinitionResolver", new GeneralDataSchemaDefinitionResolver());

        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBodyType(SchemaFieldTypeEnum.STRING);
        bodyData.setBody("""
                {
                  "dataInfo": {
                    "id": "u-1"
                  }
                }
                """);
        Request request = new Request();
        request.setBody(bodyData);

        ServerApiDataExchange exchange = new DefaultServerApiDataExchange(null, null, null);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA, request);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA,
                new ApplicationAPIData().setApi(new Api().setRequestDataDefinition(requestDataDefinition())));

        StepVerifier.create(filter.filter(exchange, currentExchange -> Mono.just("done")))
                .expectNext("done")
                .verifyComplete();

        Map<String, Object> decryptBody = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY);
        assertThat(decryptBody).containsKey("dataInfo");
        Request processedRequest = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA);
        assertThat(processedRequest.getBody().getBodyType()).isEqualTo(SchemaFieldTypeEnum.JSON);
        assertThat(processedRequest.getBody().getBody()).isInstanceOf(Map.class);
    }

    @Test
    void filterNormalizesResolvedRequestBodyData() {
        RequestDataMappingApiFilter filter = new RequestDataMappingApiFilter();
        ReflectionTestUtils.setField(filter, "dataSchemaDefinitionResolver", new GeneralDataSchemaDefinitionResolver());

        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBodyType(SchemaFieldTypeEnum.JSON);
        bodyData.setBody(Map.of("dataInfo", "{\"id\":\"u-1\"}"));
        Request request = new Request();
        request.setBody(bodyData);

        ServerApiDataExchange exchange = new DefaultServerApiDataExchange(null, null, null);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA, request);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA,
                new ApplicationAPIData().setApi(new Api().setRequestDataDefinition(requestDataDefinition())));

        StepVerifier.create(filter.filter(exchange, currentExchange -> Mono.just("done")))
                .expectNext("done")
                .verifyComplete();

        Request processedRequest = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA);
        assertThat(processedRequest.getBody().getBodyType()).isEqualTo(SchemaFieldTypeEnum.JSON);
        assertThat(processedRequest.getBody().getBody()).isInstanceOf(Map.class);
        @SuppressWarnings("unchecked")
        Map<String, Object> processedBody = (Map<String, Object>) processedRequest.getBody().getBody();
        assertThat(processedBody).containsEntry("id", "u-1");
    }

    private static String requestDataDefinition() {
        return """
                {
                  "type": "OBJECT",
                  "properties": {
                    "dataInfo": {
                      "type": "JSON",
                      "required": true,
                      "x-role": "request_data"
                    }
                  }
                }
                """;
    }
}
