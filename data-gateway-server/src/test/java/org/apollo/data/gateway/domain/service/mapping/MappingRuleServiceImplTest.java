package org.apollo.data.gateway.domain.service.mapping;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleVO;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MappingRuleServiceImplTest {

    @Test
    void listMarksBuiltinRulesAsNotDeletable() {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        when(mappingRuleRepository.list(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                new MappingRule()
                        .setId(30001L)
                        .setRuleCode("COMPOSE_SEPARATOR_VALUE")
                        .setRuleName("合成-分隔符拼接")
                        .setRuleType(MappingRuleType.COMPOSE.name())
                        .setRuleConfig("{\"type\":\"TEMPLATE\"}")
                        .setTemplateParams("[]")
                        .setStatus(true),
                new MappingRule()
                        .setId(40001L)
                        .setRuleCode("CUSTOM_COMPOSE")
                        .setRuleName("自定义合成")
                        .setRuleType(MappingRuleType.COMPOSE.name())
                        .setRuleConfig("{\"type\":\"TEMPLATE\"}")
                        .setTemplateParams("[]")
                        .setStatus(true)));
        MappingRuleServiceImpl service = service(mappingRuleRepository);

        List<MappingRuleVO> result = service.list(new MappingRuleDTO().setRuleType(MappingRuleType.COMPOSE.name()));

        assertThat(result)
                .extracting(MappingRuleVO::getRuleCode, MappingRuleVO::getBuiltin, MappingRuleVO::getDeletable)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("COMPOSE_SEPARATOR_VALUE", true, false),
                        org.assertj.core.groups.Tuple.tuple("CUSTOM_COMPOSE", false, true));
    }

    @Test
    void pageMarksBuiltinRulesAsNotDeletable() {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        Page<MappingRule> repositoryPage = new Page<>(1, 10);
        repositoryPage.setRecords(List.of(new MappingRule()
                .setId(30001L)
                .setRuleCode("DEFAULT_STATIC_VALUE")
                .setRuleName("默认值-静态值")
                .setRuleType(MappingRuleType.DEFAULT.name())
                .setRuleConfig("{\"type\":\"STATIC\"}")
                .setTemplateParams("[]")
                .setStatus(true)));
        when(mappingRuleRepository.page(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(repositoryPage);
        MappingRuleServiceImpl service = service(mappingRuleRepository);

        Page<MappingRuleVO> result = service.page(new Page<>(1, 10), new MappingRuleDTO());

        assertThat(result.getRecords())
                .singleElement()
                .satisfies(rule -> {
                    assertThat(rule.getRuleCode()).isEqualTo("DEFAULT_STATIC_VALUE");
                    assertThat(rule.getBuiltin()).isTrue();
                    assertThat(rule.getDeletable()).isFalse();
                });
    }

    @Test
    void getByIdReturnsBuiltinAndDeletableFlags() {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        when(mappingRuleRepository.getById(30001L)).thenReturn(new MappingRule()
                .setId(30001L)
                .setRuleCode("TYPE_DATE_FORMAT_VALUE")
                .setRuleName("转换-日期格式化")
                .setRuleType(MappingRuleType.TYPE_CONVERSION.name())
                .setRuleConfig("{\"type\":\"DATE_FORMAT\"}")
                .setTemplateParams("[]")
                .setStatus(true));
        MappingRuleServiceImpl service = service(mappingRuleRepository);

        MappingRuleVO result = service.getById(30001L);

        assertThat(result.getRuleType()).isEqualTo(MappingRuleType.TYPE_CONVERSION.name());
        assertThat(result.getTemplateParams()).isEqualTo("[]");
        assertThat(result.getBuiltin()).isTrue();
        assertThat(result.getDeletable()).isFalse();
    }

    @Test
    void saveRejectsRuleConfigThatDoesNotMatchRuleType() {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        MappingRuleServiceImpl service = service(mappingRuleRepository);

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
    void saveRejectsRuleConfigWithUnsupportedField() {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        MappingRuleServiceImpl service = service(mappingRuleRepository);

        MappingRuleSaveDTO dto = new MappingRuleSaveDTO()
                .setRuleCode("CONDITION_SOURCE_NOT_EMPTY_WITH_RIGHT_VALUE")
                .setRuleName("条件-源字段非空")
                .setRuleType(MappingRuleType.CONDITION.name())
                .setRuleConfig("{\"leftPath\":\"${sourceFieldPath}\",\"operator\":\"NOT_EMPTY\",\"rightValue\":\"PAID\"}")
                .setStatus(true);

        assertThatThrownBy(() -> service.save(dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("不支持的规则配置字段：rightValue");

        verify(mappingRuleRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void saveRejectsRuleConfigMissingRequiredField() {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        MappingRuleServiceImpl service = service(mappingRuleRepository);

        MappingRuleSaveDTO dto = new MappingRuleSaveDTO()
                .setRuleCode("TYPE_DECIMAL_SCALE_MISSING_ROUNDING")
                .setRuleName("转换-小数精度")
                .setRuleType(MappingRuleType.TYPE_CONVERSION.name())
                .setRuleConfig("{\"type\":\"DECIMAL_SCALE\",\"scale\":\"${scale}\"}")
                .setStatus(true);

        assertThatThrownBy(() -> service.save(dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("规则配置缺少必填字段：roundingMode");

        verify(mappingRuleRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void saveRejectsDuplicateRuleCodeBeforeInsert() {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        when(mappingRuleRepository.count(any(LambdaQueryWrapper.class))).thenReturn(1L);
        MappingRuleServiceImpl service = service(mappingRuleRepository);

        MappingRuleSaveDTO dto = new MappingRuleSaveDTO()
                .setRuleCode("DEFAULT_STATIC_VALUE")
                .setRuleName("默认值-静态值")
                .setRuleType(MappingRuleType.DEFAULT.name())
                .setRuleConfig("{\"type\":\"STATIC\",\"value\":\"${value}\"}")
                .setStatus(true);

        assertThatThrownBy(() -> service.save(dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("规则编码已存在：DEFAULT_STATIC_VALUE");

        verify(mappingRuleRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void savePersistsTemplateParams() {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        when(mappingRuleRepository.save(any(MappingRule.class))).thenReturn(true);
        MappingRuleServiceImpl service = service(mappingRuleRepository);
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
    void savePersistsSourceTemplateId() {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        when(mappingRuleRepository.save(any(MappingRule.class))).thenReturn(true);
        MappingRuleServiceImpl service = service(mappingRuleRepository);

        MappingRuleSaveDTO dto = new MappingRuleSaveDTO()
                .setRuleCode("COMPOSE_SEPARATOR_CUSTOM")
                .setRuleName("合成-分隔符拼接")
                .setRuleType(MappingRuleType.COMPOSE.name())
                .setSourceTemplateId(30001L)
                .setRuleConfig("{\"type\":\"TEMPLATE\",\"sourceFieldPaths\":[\"${sourceFieldPaths}\"],\"separator\":\"${separator}\"}")
                .setTemplateParams("[{\"name\":\"sourceFieldPaths\",\"type\":\"SOURCE_FIELD_PATHS\",\"required\":true},{\"name\":\"separator\",\"type\":\"TEXT\",\"required\":true}]")
                .setStatus(true);

        service.save(dto);

        ArgumentCaptor<MappingRule> captor = ArgumentCaptor.forClass(MappingRule.class);
        verify(mappingRuleRepository).save(captor.capture());
        assertThat(captor.getValue().getSourceTemplateId()).isEqualTo(30001L);
    }

    @Test
    void updateExplicitlyPersistsSourceTemplateId() {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        when(mappingRuleRepository.update(any(MappingRule.class), any(UpdateWrapper.class))).thenReturn(true);
        MappingRuleServiceImpl service = service(mappingRuleRepository);

        MappingRuleUpdateDTO dto = new MappingRuleUpdateDTO()
                .setId(1L)
                .setRuleCode("COMPOSE_SEPARATOR_CUSTOM")
                .setRuleName("合成-分隔符拼接")
                .setRuleType(MappingRuleType.COMPOSE.name())
                .setSourceTemplateId(30001L)
                .setRuleConfig("{\"type\":\"TEMPLATE\",\"sourceFieldPaths\":[\"${sourceFieldPaths}\"],\"separator\":\"${separator}\"}")
                .setTemplateParams("[{\"name\":\"sourceFieldPaths\",\"type\":\"SOURCE_FIELD_PATHS\",\"required\":true},{\"name\":\"separator\",\"type\":\"TEXT\",\"required\":true}]")
                .setStatus(true);

        service.updateById(dto);

        ArgumentCaptor<MappingRule> entityCaptor = ArgumentCaptor.forClass(MappingRule.class);
        ArgumentCaptor<UpdateWrapper<MappingRule>> wrapperCaptor = ArgumentCaptor.forClass(UpdateWrapper.class);
        verify(mappingRuleRepository).update(entityCaptor.capture(), wrapperCaptor.capture());
        assertThat(entityCaptor.getValue().getSourceTemplateId()).isNull();
        assertThat(wrapperCaptor.getValue().getSqlSet()).contains("source_template_id");
    }

    @Test
    void updateRejectsDuplicateRuleCodeExcludingCurrentRule() {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        when(mappingRuleRepository.count(any(LambdaQueryWrapper.class))).thenReturn(1L);
        MappingRuleServiceImpl service = service(mappingRuleRepository);

        MappingRuleUpdateDTO dto = new MappingRuleUpdateDTO()
                .setId(1L)
                .setRuleCode("DEFAULT_STATIC_VALUE")
                .setRuleName("默认值-静态值")
                .setRuleType(MappingRuleType.DEFAULT.name())
                .setRuleConfig("{\"type\":\"STATIC\",\"value\":\"${value}\"}")
                .setStatus(true);

        assertThatThrownBy(() -> service.updateById(dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("规则编码已存在：DEFAULT_STATIC_VALUE");

        verify(mappingRuleRepository, never()).update(any(MappingRule.class), any(UpdateWrapper.class));
    }

    @Test
    void saveGeneratesTemplateParamsWhenMissing() throws Exception {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        when(mappingRuleRepository.save(any(MappingRule.class))).thenReturn(true);
        MappingRuleServiceImpl service = service(mappingRuleRepository);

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
    void saveRejectsTemplateParamTypeMismatch() {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        MappingRuleServiceImpl service = service(mappingRuleRepository);

        MappingRuleSaveDTO dto = new MappingRuleSaveDTO()
                .setRuleCode("COMPOSE_SEPARATOR")
                .setRuleName("合成-分隔符拼接")
                .setRuleType(MappingRuleType.COMPOSE.name())
                .setRuleConfig("{\"type\":\"TEMPLATE\",\"sourceFieldPaths\":[\"${sourceFieldPaths}\"],\"separator\":\"${separator}\"}")
                .setTemplateParams("[{\"name\":\"sourceFieldPaths\",\"type\":\"TEXT\",\"required\":true},{\"name\":\"separator\",\"type\":\"TEXT\",\"required\":true}]")
                .setStatus(true);

        assertThatThrownBy(() -> service.save(dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("模板参数类型不匹配");

        verify(mappingRuleRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void saveRejectsUnsupportedDefaultStrategyForNonSourceFieldParam() {
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        MappingRuleServiceImpl service = service(mappingRuleRepository);

        MappingRuleSaveDTO dto = new MappingRuleSaveDTO()
                .setRuleCode("COMPOSE_SEPARATOR")
                .setRuleName("合成-分隔符拼接")
                .setRuleType(MappingRuleType.COMPOSE.name())
                .setRuleConfig("{\"type\":\"TEMPLATE\",\"sourceFieldPaths\":[\"${sourceFieldPaths}\"],\"separator\":\"${separator}\"}")
                .setTemplateParams("[{\"name\":\"sourceFieldPaths\",\"type\":\"SOURCE_FIELD_PATHS\",\"required\":true},{\"name\":\"separator\",\"type\":\"TEXT\",\"required\":true,\"defaultStrategy\":\"CURRENT_SOURCE_FIELD\"}]")
                .setStatus(true);

        assertThatThrownBy(() -> service.save(dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("仅支持源字段路径参数");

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
        MappingRuleServiceImpl service = service(mappingRuleRepository);

        assertThatThrownBy(() -> service.deleteById(30001L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("系统内置映射规则不允许删除");

        verify(mappingRuleRepository, never()).removeById(30001L);
    }

    private static MappingRuleServiceImpl service(MappingRuleRepository mappingRuleRepository) {
        return new MappingRuleServiceImpl(
                mappingRuleRepository,
                mock(FieldMappingRepository.class),
                new MappingRuleConfigParser(),
                new MappingRuleTemplateParamResolver());
    }
}
