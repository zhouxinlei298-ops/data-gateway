package org.apollo.data.gateway.infrastructure.framework.enums;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HttpCommandTypeTest {

    @Test
    void getIgnoresCaseAndReturnsNullForNullInput() {
        assertThat(HttpCommandType.get("post")).isEqualTo(HttpCommandType.POST);
        assertThat(HttpCommandType.get("POST")).isEqualTo(HttpCommandType.POST);
        assertThat(HttpCommandType.get(null)).isNull();
    }
}
