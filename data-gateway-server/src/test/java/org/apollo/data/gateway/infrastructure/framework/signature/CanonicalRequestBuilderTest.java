package org.apollo.data.gateway.infrastructure.framework.signature;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;

class CanonicalRequestBuilderTest {

    private final CanonicalRequestBuilder builder = new CanonicalRequestBuilder();

    @Test
    void buildsFixedProtocolVector() {
        String canonicalRequest = builder.build(
                "external-app",
                HttpMethod.POST,
                URI.create("https://example.com/openapi/V3/pushData"),
                "application/json",
                "sha-256=:digest=:",
                "1789000000000",
                "0123456789abcdef0123456789abcdef",
                "1",
                "HMAC-SHA256");

        assertThat(canonicalRequest).isEqualTo("""
                external-app
                POST
                /openapi/V3/pushData
                application/json
                sha-256=:digest=:
                1789000000000
                0123456789abcdef0123456789abcdef
                1
                HMAC-SHA256""");
    }

    @Test
    void sortsQueryAndAppliesRfc3986Encoding() {
        String canonicalRequest = builder.build(
                "app",
                HttpMethod.POST,
                URI.create("https://example.com/openapi/V3/pushData?z=2&a=2&a=1&space=b%20c&plus=b+c"),
                "application/json",
                "digest",
                "1",
                "nonce",
                "1",
                "HMAC-SHA256");

        assertThat(canonicalRequest.split("\n")[2])
                .isEqualTo("/openapi/V3/pushData?a=1&a=2&plus=b%2Bc&space=b%20c&z=2");
    }

    @Test
    void escapesNewlineInsideCanonicalValues() {
        String canonicalRequest = builder.build(
                "app",
                HttpMethod.POST,
                URI.create("https://example.com/openapi/V3/pushData"),
                "application/json\r\nx",
                "digest",
                "1",
                "nonce",
                "1",
                "HMAC-SHA256");

        assertThat(canonicalRequest.split("\n")[3]).isEqualTo("application/json\\r\\nx");
    }
}
