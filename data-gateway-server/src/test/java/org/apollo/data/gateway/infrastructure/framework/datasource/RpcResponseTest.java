package org.apollo.data.gateway.infrastructure.framework.datasource;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RpcResponseTest {

    @Test
    void parseRawJsonBodyToMapWhileKeepingRawBody() {
        String rawBody = """
                {
                  "success": true,
                  "data": {
                    "id": "u-1"
                  }
                }
                """;

        RpcResponse response = RpcResponse.fromRawBody(rawBody);

        assertThat(response.rawBody()).isEqualTo(rawBody);
        assertThat(response.bodyMap()).containsEntry("success", true);
        assertThat(response.bodyMap()).containsKey("data");
    }
}
