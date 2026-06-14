package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class MappingModeEnumTest {

    @Test
    void mappingModesDeclareTheirFieldRuleCapabilities() {
        assertThat(MappingModeEnum.SOURCE_VALUE.getCapability())
                .isEqualTo(new MappingModeCapability(true, false, false, true, false, false, true));
        assertThat(MappingModeEnum.STATIC_VALUE.getCapability())
                .isEqualTo(new MappingModeCapability(false, true, false, false, false, false, true));
        assertThat(MappingModeEnum.VALUE_MAPPING.getCapability())
                .isEqualTo(new MappingModeCapability(true, false, true, false, false, false, false));
        assertThat(MappingModeEnum.ADVANCED.getCapability())
                .isEqualTo(new MappingModeCapability(true, false, false, true, true, true, true));
    }

    @Test
    void mappingModeCapabilityCanBeQueriedByRuleType() {
        assertThat(MappingModeEnum.SOURCE_VALUE.getCapability().supports(MappingRuleType.DEFAULT)).isTrue();
        assertThat(MappingModeEnum.SOURCE_VALUE.getCapability().supports(MappingRuleType.CONDITION)).isFalse();
        assertThat(MappingModeEnum.STATIC_VALUE.getCapability().supports(MappingRuleType.TYPE_CONVERSION)).isTrue();
        assertThat(MappingModeEnum.VALUE_MAPPING.getCapability().supports(MappingRuleType.DEFAULT)).isFalse();
        assertThat(MappingModeEnum.ADVANCED.getCapability().supports(MappingRuleType.COMPOSE)).isTrue();
    }

    @Test
    void mappingModeCapabilityExposesSupportedRuleTypes() {
        assertThat(MappingModeEnum.SOURCE_VALUE.getCapability().supportedRuleTypes())
                .isEqualTo(Set.of(MappingRuleType.DEFAULT, MappingRuleType.TYPE_CONVERSION));
        assertThat(MappingModeEnum.STATIC_VALUE.getCapability().supportedRuleTypes())
                .isEqualTo(Set.of(MappingRuleType.TYPE_CONVERSION));
        assertThat(MappingModeEnum.VALUE_MAPPING.getCapability().supportedRuleTypes())
                .isEmpty();
        assertThat(MappingModeEnum.ADVANCED.getCapability().supportedRuleTypes())
                .isEqualTo(Set.of(
                        MappingRuleType.DEFAULT,
                        MappingRuleType.CONDITION,
                        MappingRuleType.COMPOSE,
                        MappingRuleType.TYPE_CONVERSION));
    }
}
