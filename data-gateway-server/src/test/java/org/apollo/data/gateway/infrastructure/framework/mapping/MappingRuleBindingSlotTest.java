package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.apollo.data.gateway.domain.model.dto.task.TaskFieldMappingDTO;
import org.apollo.data.gateway.domain.model.vo.task.TaskFieldMappingVO;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MappingRuleBindingSlotTest {

    @Test
    void bindingSlotsExposeRuleTypesInStableOrder() {
        assertThat(MappingRuleBindingSlot.list())
                .extracting(MappingRuleBindingSlot::ruleType)
                .containsExactly(
                        MappingRuleType.DEFAULT,
                        MappingRuleType.CONDITION,
                        MappingRuleType.COMPOSE,
                        MappingRuleType.TYPE_CONVERSION);
    }

    @Test
    void bindingSlotsReadRuleIdsFromTaskFieldMappingDto() {
        TaskFieldMappingDTO dto = new TaskFieldMappingDTO()
                .setDefaultRuleId(101L)
                .setConditionRuleId(102L)
                .setComposeRuleId(103L)
                .setTypeConversionRuleId(104L);

        assertThat(MappingRuleBindingSlot.DEFAULT.ruleId(dto)).isEqualTo(101L);
        assertThat(MappingRuleBindingSlot.CONDITION.ruleId(dto)).isEqualTo(102L);
        assertThat(MappingRuleBindingSlot.COMPOSE.ruleId(dto)).isEqualTo(103L);
        assertThat(MappingRuleBindingSlot.TYPE_CONVERSION.ruleId(dto)).isEqualTo(104L);
    }

    @Test
    void bindingSlotsReadAndWriteRuleIdsOnFieldMapping() {
        FieldMapping mapping = new FieldMapping();

        MappingRuleBindingSlot.DEFAULT.setRuleId(mapping, 101L);
        MappingRuleBindingSlot.CONDITION.setRuleId(mapping, 102L);
        MappingRuleBindingSlot.COMPOSE.setRuleId(mapping, 103L);
        MappingRuleBindingSlot.TYPE_CONVERSION.setRuleId(mapping, 104L);

        assertThat(MappingRuleBindingSlot.DEFAULT.ruleId(mapping)).isEqualTo(101L);
        assertThat(MappingRuleBindingSlot.CONDITION.ruleId(mapping)).isEqualTo(102L);
        assertThat(MappingRuleBindingSlot.COMPOSE.ruleId(mapping)).isEqualTo(103L);
        assertThat(MappingRuleBindingSlot.TYPE_CONVERSION.ruleId(mapping)).isEqualTo(104L);
        assertThat(MappingRuleBindingSlot.DEFAULT.bind(mapping).hasRule()).isTrue();
    }

    @Test
    void bindingSlotsExposeRuleIdColumns() {
        FieldMapping mapping = new FieldMapping()
                .setDefaultRuleId(101L)
                .setConditionRuleId(102L)
                .setComposeRuleId(103L)
                .setTypeConversionRuleId(104L);

        assertThat(MappingRuleBindingSlot.DEFAULT.ruleIdColumn().apply(mapping)).isEqualTo(101L);
        assertThat(MappingRuleBindingSlot.CONDITION.ruleIdColumn().apply(mapping)).isEqualTo(102L);
        assertThat(MappingRuleBindingSlot.COMPOSE.ruleIdColumn().apply(mapping)).isEqualTo(103L);
        assertThat(MappingRuleBindingSlot.TYPE_CONVERSION.ruleIdColumn().apply(mapping)).isEqualTo(104L);
    }

    @Test
    void bindingSlotsWriteRuleIdsOnTaskFieldMappingVo() {
        TaskFieldMappingVO vo = new TaskFieldMappingVO();

        MappingRuleBindingSlot.DEFAULT.setRuleId(vo, 101L);
        MappingRuleBindingSlot.CONDITION.setRuleId(vo, 102L);
        MappingRuleBindingSlot.COMPOSE.setRuleId(vo, 103L);
        MappingRuleBindingSlot.TYPE_CONVERSION.setRuleId(vo, 104L);

        assertThat(vo.getDefaultRuleId()).isEqualTo(101L);
        assertThat(vo.getConditionRuleId()).isEqualTo(102L);
        assertThat(vo.getComposeRuleId()).isEqualTo(103L);
        assertThat(vo.getTypeConversionRuleId()).isEqualTo(104L);
    }

    @Test
    void bindingSlotsReadRuleObjectsFromFieldMapping() {
        MappingRule defaultRule = new MappingRule().setRuleType(MappingRuleType.DEFAULT.name());
        MappingRule conditionRule = new MappingRule().setRuleType(MappingRuleType.CONDITION.name());
        MappingRule composeRule = new MappingRule().setRuleType(MappingRuleType.COMPOSE.name());
        MappingRule typeConversionRule = new MappingRule().setRuleType(MappingRuleType.TYPE_CONVERSION.name());
        FieldMapping mapping = new FieldMapping()
                .setDefaultRule(defaultRule)
                .setConditionRule(conditionRule)
                .setComposeRule(composeRule)
                .setTypeConversionRule(typeConversionRule);

        assertThat(MappingRuleBindingSlot.DEFAULT.rule(mapping)).isSameAs(defaultRule);
        assertThat(MappingRuleBindingSlot.CONDITION.rule(mapping)).isSameAs(conditionRule);
        assertThat(MappingRuleBindingSlot.COMPOSE.rule(mapping)).isSameAs(composeRule);
        assertThat(MappingRuleBindingSlot.TYPE_CONVERSION.rule(mapping)).isSameAs(typeConversionRule);
    }

    @Test
    void bindingSlotsWriteRuleObjectsOnFieldMapping() {
        MappingRule defaultRule = new MappingRule().setRuleType(MappingRuleType.DEFAULT.name());
        MappingRule conditionRule = new MappingRule().setRuleType(MappingRuleType.CONDITION.name());
        MappingRule composeRule = new MappingRule().setRuleType(MappingRuleType.COMPOSE.name());
        MappingRule typeConversionRule = new MappingRule().setRuleType(MappingRuleType.TYPE_CONVERSION.name());
        FieldMapping mapping = new FieldMapping();

        MappingRuleBindingSlot.DEFAULT.setRule(mapping, defaultRule);
        MappingRuleBindingSlot.CONDITION.setRule(mapping, conditionRule);
        MappingRuleBindingSlot.COMPOSE.setRule(mapping, composeRule);
        MappingRuleBindingSlot.TYPE_CONVERSION.setRule(mapping, typeConversionRule);

        assertThat(mapping.getDefaultRule()).isSameAs(defaultRule);
        assertThat(mapping.getConditionRule()).isSameAs(conditionRule);
        assertThat(mapping.getComposeRule()).isSameAs(composeRule);
        assertThat(mapping.getTypeConversionRule()).isSameAs(typeConversionRule);
    }
}
