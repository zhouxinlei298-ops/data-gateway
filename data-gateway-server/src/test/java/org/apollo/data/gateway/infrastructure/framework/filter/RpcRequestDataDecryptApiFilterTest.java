package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.decrypt.ApiDataDecryptExecutor;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.entity.RpcRequest;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.web.DefaultServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.gateway.common.entity.ApplicationData;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RpcRequestDataDecryptApiFilterTest {

    @Test
    void filterInfersJsonBodyTypeAfterDecryptingPlainJsonParam() {
        RequestDataDecryptApiFilter filter = new RequestDataDecryptApiFilter(new ApiDataDecryptExecutor(null));
        RequestDataParam requestDataParam = new RequestDataParam()
                .setParam("""
                        {
                          "dataInfo": {
                            "id": "u-1"
                          }
                        }
                        """);
        ServerApiDataExchange exchange = new DefaultServerApiDataExchange(requestDataParam, null, null);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA,
                new ApplicationAPIData()
                        .setApplicationData(new ApplicationData())
                        .setApi(new Api().setRequestIsEncrypted(false)));

        StepVerifier.create(filter.filter(exchange, currentExchange -> Mono.just("done")))
                .expectNext("done")
                .verifyComplete();

        RpcRequest rpcRequest = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY);
        assertThat(rpcRequest).isNull();
        RequestBodyData sourceDecryptBody = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY);
        assertThat(sourceDecryptBody.getBodyType()).isEqualTo(SchemaFieldTypeEnum.JSON);
        assertThat(sourceDecryptBody.getBody()).isInstanceOf(Map.class);
    }
}
