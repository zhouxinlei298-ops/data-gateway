package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MappingRuleSkeletonProviderTest {

    private final MappingRuleSkeletonProvider provider = new MappingRuleSkeletonProvider();

    @Test
    void requiredTemplateParamNamesReturnsRequiredNamesInOrder() {
        assertThat(provider.requiredTemplateParamNames("""
                [
                  {"name":"sourcePattern","required":true},
                  {"name":"targetPattern","required":false},
                  {"name":"roundingMode","required":true}
                ]
                """))
                .containsExactly("sourcePattern", "roundingMode");
    }

    @Test
    void requiredTemplateParamNamesTreatsBlankAndNonArrayAsEmpty() {
        assertThat(provider.requiredTemplateParamNames(null)).isEmpty();
        assertThat(provider.requiredTemplateParamNames("")).isEmpty();
        assertThat(provider.requiredTemplateParamNames("{\"name\":\"sourcePattern\"}")).isEmpty();
    }

    @Test
    void requiredTemplateParamNamesRejectsInvalidJson() {
        assertThatThrownBy(() -> provider.requiredTemplateParamNames("[{\"name\":\"sourcePattern\"}"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("模板参数配置不是合法JSON");
    }
}
