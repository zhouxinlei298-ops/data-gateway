package org.apollo.data.gateway.domain.service.mapping;

import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleSaveDTO;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.MappingRuleRepository;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleConfigParser;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleTemplateParamResolver;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleType;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.fasterxml.jackson.databind.JsonNode;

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
                new MappingRuleConfigParser(),
                new MappingRuleTemplateParamResolver());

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
                new MappingRuleConfigParser(),
                new MappingRuleTemplateParamResolver());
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
    void saveGeneratesTemplateParamsWhenMissing() throws Exception {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        when(mappingRuleRepository.save(any(MappingRule.class))).thenReturn(true);
        MappingRuleServiceImpl service = new MappingRuleServiceImpl(
                mappingRuleRepository,
                mock(FieldMappingRepository.class),
                new MappingRuleConfigParser(),
                new MappingRuleTemplateParamResolver());

        MappingRuleSaveDTO dto = new MappingRuleSaveDTO()
                .setRuleCode("CONDITION_SOURCE_EQ")
                .setRuleName("条件-源字段等于指定值")
                .setRuleType(MappingRuleType.CONDITION.name())
                .setRuleConfig("{\"leftPath\":\"${sourceFieldPath}\",\"operator\":\"EQ\",\"rightValue\":\"PAID\"}")
                .setStatus(true);

        service.save(dto);

        ArgumentCaptor<MappingRule> captor = ArgumentCaptor.forClass(MappingRule.class);
        verify(mappingRuleRepository).save(captor.capture());
        JsonNode templateParams = DataMappingRequestResolver.OBJECT_MAPPER.readTree(captor.getValue().getTemplateParams());
        assertThat(templateParams).hasSize(1);
        assertThat(templateParams.get(0).get("name").asText()).isEqualTo("sourceFieldPath");
        assertThat(templateParams.get(0).get("type").asText()).isEqualTo("SOURCE_FIELD_PATH");
        assertThat(templateParams.get(0).get("required").asBoolean()).isTrue();
    }

    @Test
    void saveGeneratesTemplateParamsForConditionRightValuePlaceholder() throws Exception {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        when(mappingRuleRepository.save(any(MappingRule.class))).thenReturn(true);
        MappingRuleServiceImpl service = new MappingRuleServiceImpl(
                mappingRuleRepository,
                mock(FieldMappingRepository.class),
                new MappingRuleConfigParser(),
                new MappingRuleTemplateParamResolver());

        MappingRuleSaveDTO dto = new MappingRuleSaveDTO()
                .setRuleCode("CONDITION_SOURCE_EQ_DYNAMIC")
                .setRuleName("条件-源字段等于动态值")
                .setRuleType(MappingRuleType.CONDITION.name())
                .setRuleConfig("{\"leftPath\":\"${sourceFieldPath}\",\"operator\":\"EQ\",\"rightValue\":\"${rightValue}\"}")
                .setStatus(true);

        service.save(dto);

        ArgumentCaptor<MappingRule> captor = ArgumentCaptor.forClass(MappingRule.class);
        verify(mappingRuleRepository).save(captor.capture());
        JsonNode templateParams = DataMappingRequestResolver.OBJECT_MAPPER.readTree(captor.getValue().getTemplateParams());
        assertThat(templateParams).hasSize(2);
        assertThat(templateParams.get(0).get("name").asText()).isEqualTo("sourceFieldPath");
        assertThat(templateParams.get(1).get("name").asText()).isEqualTo("rightValue");
    }

    @Test
    void saveRejectsTemplateParamsMissingRuleConfigPlaceholder() {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        MappingRuleServiceImpl service = new MappingRuleServiceImpl(
                mappingRuleRepository,
                mock(FieldMappingRepository.class),
                new MappingRuleConfigParser(),
                new MappingRuleTemplateParamResolver());

        MappingRuleSaveDTO dto = new MappingRuleSaveDTO()
                .setRuleCode("COMPOSE_FULL_NAME")
                .setRuleName("合成-姓名拼接")
                .setRuleType(MappingRuleType.COMPOSE.name())
                .setRuleConfig("{\"type\":\"TEMPLATE\",\"sourceFieldPaths\":[\"${sourceFieldPaths}\"],\"template\":\"${firstName} ${lastName}\"}")
                .setTemplateParams("[{\"name\":\"template\",\"type\":\"TEXT\",\"required\":true}]")
                .setStatus(true);

        assertThatThrownBy(() -> service.save(dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("模板参数缺少规则占位符");

        verify(mappingRuleRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void saveAllowsComposeRuntimeTemplatePlaceholders() {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        when(mappingRuleRepository.save(any(MappingRule.class))).thenReturn(true);
        MappingRuleServiceImpl service = new MappingRuleServiceImpl(
                mappingRuleRepository,
                mock(FieldMappingRepository.class),
                new MappingRuleConfigParser(),
                new MappingRuleTemplateParamResolver());

        MappingRuleSaveDTO dto = new MappingRuleSaveDTO()
                .setRuleCode("COMPOSE_FULL_NAME")
                .setRuleName("合成-姓名拼接")
                .setRuleType(MappingRuleType.COMPOSE.name())
                .setRuleConfig("{\"type\":\"TEMPLATE\",\"sourceFieldPaths\":[\"${sourceFieldPaths}\"],\"template\":\"${firstName} ${lastName}\"}")
                .setTemplateParams("[{\"name\":\"sourceFieldPaths\",\"type\":\"SOURCE_FIELD_PATHS\",\"required\":true},{\"name\":\"template\",\"type\":\"TEXT\",\"required\":true}]")
                .setStatus(true);

        service.save(dto);

        verify(mappingRuleRepository).save(any(MappingRule.class));
    }

    @Test
    void saveGeneratesTemplateParamsForComposeSeparatorPlaceholder() throws Exception {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        when(mappingRuleRepository.save(any(MappingRule.class))).thenReturn(true);
        MappingRuleServiceImpl service = new MappingRuleServiceImpl(
                mappingRuleRepository,
                mock(FieldMappingRepository.class),
                new MappingRuleConfigParser(),
                new MappingRuleTemplateParamResolver());

        MappingRuleSaveDTO dto = new MappingRuleSaveDTO()
                .setRuleCode("COMPOSE_SEPARATOR")
                .setRuleName("合成-分隔符拼接")
                .setRuleType(MappingRuleType.COMPOSE.name())
                .setRuleConfig("{\"type\":\"TEMPLATE\",\"sourceFieldPaths\":[\"${sourceFieldPaths}\"],\"separator\":\"${separator}\"}")
                .setStatus(true);

        service.save(dto);

        ArgumentCaptor<MappingRule> captor = ArgumentCaptor.forClass(MappingRule.class);
        verify(mappingRuleRepository).save(captor.capture());
        JsonNode templateParams = DataMappingRequestResolver.OBJECT_MAPPER.readTree(captor.getValue().getTemplateParams());
        assertThat(templateParams).hasSize(2);
        assertThat(templateParams.get(0).get("name").asText()).isEqualTo("sourceFieldPaths");
        assertThat(templateParams.get(1).get("name").asText()).isEqualTo("separator");
    }

    @Test
    void saveGeneratesTypeConversionTemplateParamsFromRuleType() throws Exception {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        when(mappingRuleRepository.save(any(MappingRule.class))).thenReturn(true);
        MappingRuleServiceImpl service = new MappingRuleServiceImpl(
                mappingRuleRepository,
                mock(FieldMappingRepository.class),
                new MappingRuleConfigParser(),
                new MappingRuleTemplateParamResolver());

        MappingRuleSaveDTO dto = new MappingRuleSaveDTO()
                .setRuleCode("TYPE_DATE_FORMAT")
                .setRuleName("转换-日期格式化")
                .setRuleType(MappingRuleType.TYPE_CONVERSION.name())
                .setRuleConfig("{\"type\":\"DATE_FORMAT\",\"sourcePattern\":\"yyyyMMdd\",\"targetPattern\":\"yyyy-MM-dd\"}")
                .setStatus(true);

        service.save(dto);

        ArgumentCaptor<MappingRule> captor = ArgumentCaptor.forClass(MappingRule.class);
        verify(mappingRuleRepository).save(captor.capture());
        JsonNode templateParams = DataMappingRequestResolver.OBJECT_MAPPER.readTree(captor.getValue().getTemplateParams());
        assertThat(templateParams).hasSize(2);
        assertThat(templateParams.get(0).get("name").asText()).isEqualTo("sourcePattern");
        assertThat(templateParams.get(1).get("name").asText()).isEqualTo("targetPattern");
    }

    @Test
    void saveGeneratesTemplateParamsForTypeConversionPlaceholders() throws Exception {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        when(mappingRuleRepository.save(any(MappingRule.class))).thenReturn(true);
        MappingRuleServiceImpl service = new MappingRuleServiceImpl(
                mappingRuleRepository,
                mock(FieldMappingRepository.class),
                new MappingRuleConfigParser(),
                new MappingRuleTemplateParamResolver());

        MappingRuleSaveDTO dto = new MappingRuleSaveDTO()
                .setRuleCode("TYPE_DECIMAL_SCALE_DYNAMIC")
                .setRuleName("转换-动态金额精度")
                .setRuleType(MappingRuleType.TYPE_CONVERSION.name())
                .setRuleConfig("{\"type\":\"DECIMAL_SCALE\",\"scale\":\"${scale}\",\"roundingMode\":\"${roundingMode}\"}")
                .setStatus(true);

        service.save(dto);

        ArgumentCaptor<MappingRule> captor = ArgumentCaptor.forClass(MappingRule.class);
        verify(mappingRuleRepository).save(captor.capture());
        JsonNode templateParams = DataMappingRequestResolver.OBJECT_MAPPER.readTree(captor.getValue().getTemplateParams());
        assertThat(templateParams).hasSize(2);
        assertThat(templateParams.get(0).get("name").asText()).isEqualTo("scale");
        assertThat(templateParams.get(0).get("type").asText()).isEqualTo("NUMBER");
        assertThat(templateParams.get(1).get("name").asText()).isEqualTo("roundingMode");
        assertThat(templateParams.get(1).get("type").asText()).isEqualTo("SELECT");
    }

    @Test
    void saveGeneratesTemplateParamsForBooleanArrayPlaceholders() throws Exception {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        when(mappingRuleRepository.save(any(MappingRule.class))).thenReturn(true);
        MappingRuleServiceImpl service = new MappingRuleServiceImpl(
                mappingRuleRepository,
                mock(FieldMappingRepository.class),
                new MappingRuleConfigParser(),
                new MappingRuleTemplateParamResolver());

        MappingRuleSaveDTO dto = new MappingRuleSaveDTO()
                .setRuleCode("TYPE_BOOLEAN_NORMALIZE_DYNAMIC")
                .setRuleName("转换-动态布尔归一")
                .setRuleType(MappingRuleType.TYPE_CONVERSION.name())
                .setRuleConfig("{\"type\":\"BOOLEAN_NORMALIZE\",\"trueValues\":[\"${trueValues}\"],\"falseValues\":[\"${falseValues}\"]}")
                .setStatus(true);

        service.save(dto);

        ArgumentCaptor<MappingRule> captor = ArgumentCaptor.forClass(MappingRule.class);
        verify(mappingRuleRepository).save(captor.capture());
        JsonNode templateParams = DataMappingRequestResolver.OBJECT_MAPPER.readTree(captor.getValue().getTemplateParams());
        assertThat(templateParams).hasSize(2);
        assertThat(templateParams.get(0).get("name").asText()).isEqualTo("trueValues");
        assertThat(templateParams.get(0).get("type").asText()).isEqualTo("TEXT_ARRAY");
        assertThat(templateParams.get(1).get("name").asText()).isEqualTo("falseValues");
        assertThat(templateParams.get(1).get("type").asText()).isEqualTo("TEXT_ARRAY");
    }

    @Test
    void saveRejectsInvalidTemplateParamsJson() {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        MappingRuleServiceImpl service = new MappingRuleServiceImpl(
                mappingRuleRepository,
                mock(FieldMappingRepository.class),
                new MappingRuleConfigParser(),
                new MappingRuleTemplateParamResolver());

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

    @Test
    void saveRejectsTemplateParamsThatAreNotArray() {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        MappingRuleServiceImpl service = new MappingRuleServiceImpl(
                mappingRuleRepository,
                mock(FieldMappingRepository.class),
                new MappingRuleConfigParser(),
                new MappingRuleTemplateParamResolver());

        MappingRuleSaveDTO dto = new MappingRuleSaveDTO()
                .setRuleCode("CONDITION_SOURCE_EQ")
                .setRuleName("条件-源字段等于指定值")
                .setRuleType(MappingRuleType.CONDITION.name())
                .setRuleConfig("{\"leftPath\":\"${sourceFieldPath}\",\"operator\":\"EQ\",\"rightValue\":\"PAID\"}")
                .setTemplateParams("{\"name\":\"sourceFieldPath\"}")
                .setStatus(true);

        assertThatThrownBy(() -> service.save(dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("模板参数配置必须是数组JSON");

        verify(mappingRuleRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void deleteRejectsBuiltinRule() {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        when(mappingRuleRepository.getById(30001L)).thenReturn(new MappingRule()
                .setId(30001L)
                .setRuleCode("COMPOSE_SEPARATOR_VALUE"));
        MappingRuleServiceImpl service = new MappingRuleServiceImpl(
                mappingRuleRepository,
                mock(FieldMappingRepository.class),
                new MappingRuleConfigParser(),
                new MappingRuleTemplateParamResolver());

        assertThatThrownBy(() -> service.deleteById(30001L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("系统内置映射规则不允许删除");

        verify(mappingRuleRepository, never()).removeById(30001L);
    }
}
