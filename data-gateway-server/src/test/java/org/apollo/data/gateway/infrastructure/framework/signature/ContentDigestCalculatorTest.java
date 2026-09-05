package org.apollo.data.gateway.infrastructure.framework.signature;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class ContentDigestCalculatorTest {

    private final ContentDigestCalculator calculator = new ContentDigestCalculator();

    @Test
    void digestCoversExactRawBodyBytesIncludingEmptyBody() throws NoSuchAlgorithmException {
        byte[] body = "{\"code\":\"code\",\"param\":\"中文\"}".getBytes(StandardCharsets.UTF_8);
        String expected = "sha-256=:" + Base64.getEncoder().encodeToString(
                MessageDigest.getInstance("SHA-256").digest(body)) + ":";

        assertThat(calculator.calculate(body)).isEqualTo(expected);
        assertThat(calculator.matches(expected, body)).isTrue();
        assertThat(calculator.matches(expected, (body + " ").getBytes(StandardCharsets.UTF_8))).isFalse();
        assertThat(calculator.matches(calculator.calculate(new byte[0]), new byte[0])).isTrue();
    }
}
