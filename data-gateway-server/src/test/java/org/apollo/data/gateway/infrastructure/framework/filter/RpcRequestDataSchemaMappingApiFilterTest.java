package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.RpcRequest;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.GeneralDataSchemaDefinitionResolver;
import org.apollo.data.gateway.infrastructure.framework.resolver.RequestBodyDataResolver;
import org.apollo.data.gateway.infrastructure.framework.web.DefaultServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;

class RpcRequestDataSchemaMappingApiFilterTest {

    @Test
    void filterParsesJsonObjectStringBodyEvenWhenBodyTypeIsString() {
        RequestDataSchemaMappingApiFilter filter = new RequestDataSchemaMappingApiFilter();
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
        ServerApiDataExchange exchange = new DefaultServerApiDataExchange(null, null, null);
        RequestBodyData sourceDecryptBody = RequestBodyDataResolver.normalizeBody(bodyData);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY, sourceDecryptBody);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA,
                new ApplicationAPIData().setApi(new Api().setRequestDataDefinition(requestDataDefinition())));

        StepVerifier.create(filter.filter(exchange, currentExchange -> Mono.just("done")))
                .expectNext("done")
                .verifyComplete();

        RequestBodyData decryptBody = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY);
        assertThat(decryptBody).isSameAs(sourceDecryptBody);
        assertThat(decryptBody.getBodyType()).isEqualTo(SchemaFieldTypeEnum.JSON);
        RpcRequest processedRpcRequest = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY);
        assertThat(processedRpcRequest.getBody().getBodyType()).isEqualTo(SchemaFieldTypeEnum.JSON);
        assertThat(processedRpcRequest.getBody().getBody()).isInstanceOf(Map.class);
    }

    @Test
    void filterNormalizesResolvedRequestBodyData() {
        RequestDataSchemaMappingApiFilter filter = new RequestDataSchemaMappingApiFilter();
        ReflectionTestUtils.setField(filter, "dataSchemaDefinitionResolver", new GeneralDataSchemaDefinitionResolver());

        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBodyType(SchemaFieldTypeEnum.JSON);
        bodyData.setBody(Map.of("dataInfo", "{\"id\":\"u-1\"}"));
        RpcRequest rpcRequest = new RpcRequest();
        rpcRequest.setBody(bodyData);

        ServerApiDataExchange exchange = new DefaultServerApiDataExchange(null, null, null);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY, rpcRequest);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA,
                new ApplicationAPIData().setApi(new Api().setRequestDataDefinition(requestDataDefinition())));

        StepVerifier.create(filter.filter(exchange, currentExchange -> Mono.just("done")))
                .expectNext("done")
                .verifyComplete();

        RpcRequest processedRpcRequest = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY);
        assertThat(processedRpcRequest.getBody().getBodyType()).isEqualTo(SchemaFieldTypeEnum.JSON);
        assertThat(processedRpcRequest.getBody().getBody()).isInstanceOf(Map.class);
        @SuppressWarnings("unchecked")
        Map<String, Object> processedBody = (Map<String, Object>) processedRpcRequest.getBody().getBody();
        assertThat(processedBody).containsEntry("id", "u-1");
    }

    @Test
    void filterCreatesRequestWrapperFromDecryptBodyOnce() {
        RequestDataSchemaMappingApiFilter filter = new RequestDataSchemaMappingApiFilter();
        ReflectionTestUtils.setField(filter, "dataSchemaDefinitionResolver", new GeneralDataSchemaDefinitionResolver());

        RequestBodyData decryptBody = RequestBodyDataResolver.normalizeBody("""
                {
                  "dataInfo": {
                    "id": "u-1"
                  }
                }
                """, SchemaFieldTypeEnum.STRING);

        CountingExchange exchange = new CountingExchange();
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY, decryptBody);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA,
                new ApplicationAPIData().setApi(new Api().setRequestDataDefinition(requestDataDefinition())));

        StepVerifier.create(filter.filter(exchange, currentExchange -> Mono.just("done")))
                .expectNext("done")
                .verifyComplete();

        assertThat(exchange.attributes.putCount(GatewayConstant.GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY)).isOne();
        RpcRequest processedRpcRequest = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY);
        assertThat(processedRpcRequest.getBody().getBody()).isEqualTo(Map.of("id", "u-1"));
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

    private static final class CountingExchange extends DefaultServerApiDataExchange {

        private final CountingAttributes attributes = new CountingAttributes();

        private CountingExchange() {
            super(null, null, null);
        }

        @Override
        public Map<String, Object> getAttributes() {
            return attributes;
        }
    }

    private static final class CountingAttributes extends ConcurrentHashMap<String, Object> {

        private final Map<String, Integer> putCounts = new ConcurrentHashMap<>();

        @Override
        public Object put(String key, Object value) {
            putCounts.merge(key, 1, Integer::sum);
            return super.put(key, value);
        }

        void resetPutCount(String key) {
            putCounts.remove(key);
        }

        int putCount(String key) {
            return putCounts.getOrDefault(key, 0);
        }
    }
}
