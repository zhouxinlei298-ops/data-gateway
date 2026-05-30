package org.apollo.data.gateway.infrastructure.framework.utils;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RuntimeDataMaskerTest {

    @Test
    void sanitizeForStorageMasksSensitiveKeysInsideNestedMapsAndLists() {
        String result = RuntimeDataMasker.sanitizeForStorage(Map.of(
                "username", "zhangsan",
                "password", "p-1",
                "profile", Map.of(
                        "phoneNumber", "13800000000",
                        "idCard", "330000000000000000"
                ),
                "items", List.of(Map.of("accessToken", "token-1", "name", "item-1"))
        ));

        assertThat(result)
                .contains("\"username\":\"zhangsan\"")
                .contains("\"password\":\"******\"")
                .contains("\"phoneNumber\":\"******\"")
                .contains("\"idCard\":\"******\"")
                .contains("\"accessToken\":\"******\"")
                .contains("\"name\":\"item-1\"")
                .doesNotContain("p-1")
                .doesNotContain("13800000000")
                .doesNotContain("330000000000000000")
                .doesNotContain("token-1");
    }

    @Test
    void sanitizeForStorageParsesJsonStringBeforeMasking() {
        String result = RuntimeDataMasker.sanitizeForStorage("""
                {"dataInfo":{"secret":"s-1","phone":"13800000000"}}
                """);

        assertThat(result)
                .contains("\"secret\":\"******\"")
                .contains("\"phone\":\"******\"")
                .doesNotContain("s-1")
                .doesNotContain("13800000000");
    }

    @Test
    void sanitizeForStorageTruncatesLargePayload() {
        String result = RuntimeDataMasker.sanitizeForStorage("x".repeat(RuntimeDataMasker.MAX_RUNTIME_BODY_LENGTH + 10));

        assertThat(result)
                .hasSize(RuntimeDataMasker.MAX_RUNTIME_BODY_LENGTH + RuntimeDataMasker.TRUNCATED_SUFFIX.length())
                .endsWith(RuntimeDataMasker.TRUNCATED_SUFFIX);
    }
}
