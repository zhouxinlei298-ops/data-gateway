package org.apollo.data.gateway.infrastructure.framework.utils;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * {@link SensitiveDataMasker} 单测：验收要求覆盖手机号/密码/token 三类掩码。
 *
 * @author data-gateway 性能优化 T1
 */
class SensitiveDataMaskerTest {

    @Test
    void maskNullAndEmptyReturnAsIs() {
        assertThat(SensitiveDataMasker.mask(null)).isNull();
        assertThat(SensitiveDataMasker.mask("")).isEmpty();
    }

    @Test
    void maskPasswordFieldInJson() {
        String input = "{\"username\":\"alice\",\"password\":\"P@ssw0rd123\"}";
        String masked = SensitiveDataMasker.mask(input);
        assertThat(masked).contains("\"password\":\"***\"");
        assertThat(masked).doesNotContain("P@ssw0rd123");
        assertThat(masked).contains("\"username\":\"alice\"");
    }

    @Test
    void maskTokenAndAuthorizationFields() {
        String input = "{\"token\":\"abc.def.ghi\",\"Authorization\":\"Bearer xyz\",\"refreshToken\":\"r-1\"}";
        String masked = SensitiveDataMasker.mask(input);
        assertThat(masked).contains("\"token\":\"***\"");
        assertThat(masked).doesNotContain("abc.def.ghi");
        assertThat(masked).doesNotContain("Bearer xyz");
        assertThat(masked).doesNotContain("r-1");
    }

    @Test
    void maskPhoneNumberFieldKeepsHeadAndTail() {
        String input = "{\"mobile\":\"13812345678\",\"phoneNumber\":\"13987654321\"}";
        String masked = SensitiveDataMasker.mask(input);
        assertThat(masked).contains("\"mobile\":\"138****5678\"");
        assertThat(masked).contains("\"phoneNumber\":\"139****4321\"");
        assertThat(masked).doesNotContain("13812345678");
    }

    @Test
    void maskBarePhoneInFreeText() {
        String input = "用户 13812345678 提交了工单";
        String masked = SensitiveDataMasker.mask(input);
        assertThat(masked).isEqualTo("用户 138****5678 提交了工单");
    }

    @Test
    void nonSensitiveContentUnchanged() {
        String input = "{\"code\":\"loadtest_model\",\"appId\":\"LOADTEST_SOURCE_APP\"}";
        assertThat(SensitiveDataMasker.mask(input)).isEqualTo(input);
    }
}
