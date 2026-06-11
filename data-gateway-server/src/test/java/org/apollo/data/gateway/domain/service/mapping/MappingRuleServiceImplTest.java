package org.apollo.data.gateway.domain.service.mapping;

import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleSaveDTO;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.MappingRuleRepository;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleConfigParser;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleType;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MappingRuleServiceImplTest {

    @Test
    void saveRejectsRuleConfigThatDoesNotMatchRuleType() {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        MappingRuleServiceImpl service = new MappingRuleServiceImpl(
                mappingRuleRepository,
                mock(FieldMappingRepository.class),
                new MappingRuleConfigParser());

        MappingRuleSaveDTO dto = new MappingRuleSaveDTO()
                .setRuleCode("DEFAULT_UNKNOWN")
                .setRuleName("默认未知值")
                .setRuleType(MappingRuleType.DEFAULT.name())
                .setRuleConfig("{\"leftPath\":\"/status\",\"operator\":\"EQ\",\"rightValue\":\"PAID\"}")
                .setStatus(true);

        assertThatThrownBy(() -> service.save(dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("非法映射规则配置");

        verify(mappingRuleRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void savePersistsTemplateParams() {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        when(mappingRuleRepository.save(any(MappingRule.class))).thenReturn(true);
        MappingRuleServiceImpl service = new MappingRuleServiceImpl(
                mappingRuleRepository,
                mock(FieldMappingRepository.class),
                new MappingRuleConfigParser());
        String templateParams = """
                [{"name":"sourceFieldPath","type":"SOURCE_FIELD_PATH","required":true}]
                """;

        MappingRuleSaveDTO dto = new MappingRuleSaveDTO()
                .setRuleCode("CONDITION_SOURCE_EQ")
                .setRuleName("条件-源字段等于指定值")
                .setRuleType(MappingRuleType.CONDITION.name())
                .setRuleConfig("{\"leftPath\":\"${sourceFieldPath}\",\"operator\":\"EQ\",\"rightValue\":\"PAID\"}")
                .setTemplateParams(templateParams)
                .setStatus(true);

        service.save(dto);

        ArgumentCaptor<MappingRule> captor = ArgumentCaptor.forClass(MappingRule.class);
        verify(mappingRuleRepository).save(captor.capture());
        assertThat(captor.getValue().getTemplateParams()).isEqualTo(templateParams);
    }

    @Test
    void saveRejectsInvalidTemplateParamsJson() {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        MappingRuleServiceImpl service = new MappingRuleServiceImpl(
                mappingRuleRepository,
                mock(FieldMappingRepository.class),
                new MappingRuleConfigParser());

        MappingRuleSaveDTO dto = new MappingRuleSaveDTO()
                .setRuleCode("CONDITION_SOURCE_EQ")
                .setRuleName("条件-源字段等于指定值")
                .setRuleType(MappingRuleType.CONDITION.name())
                .setRuleConfig("{\"leftPath\":\"${sourceFieldPath}\",\"operator\":\"EQ\",\"rightValue\":\"PAID\"}")
                .setTemplateParams("[{\"name\":\"sourceFieldPath\"}")
                .setStatus(true);

        assertThatThrownBy(() -> service.save(dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("模板参数配置不是合法JSON");

        verify(mappingRuleRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }
}
