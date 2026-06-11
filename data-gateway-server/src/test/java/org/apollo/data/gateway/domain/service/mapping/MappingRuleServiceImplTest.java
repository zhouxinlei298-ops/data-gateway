package org.apollo.data.gateway.domain.service.mapping;

import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleSaveDTO;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.MappingRuleRepository;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleConfigParser;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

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
}
