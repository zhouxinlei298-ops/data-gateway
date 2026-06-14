package org.apollo.data.gateway.domain.service.mapping;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.support.ArgumentException;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleTemplateSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleTemplateQuery;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleTemplateUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingModeVO;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleSkeletonVO;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleTemplateVO;
import org.apollo.data.gateway.domain.repository.mapping.MappingRuleTemplateRepository;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRuleTemplate;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingModeCapability;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingModeEnum;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleSkeletonComponent;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleSkeletonProvider;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleTemplateValidator;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MappingRuleTemplateServiceImplTest {

    @Test
    void listReturnsEnabledTypeConversionTemplates() {
        MappingRuleTemplateRepository repository = mock(MappingRuleTemplateRepository.class);
        when(repository.list(any(Wrapper.class))).thenReturn(List.of(
                template(40001L, "TYPE_DATE_FORMAT_VALUE", "日期格式转换", MappingRuleType.TYPE_CONVERSION.name(),
                        "{\"type\":\"DATE_FORMAT\",\"sourcePattern\":\"${sourcePattern}\",\"targetPattern\":\"${targetPattern}\"}",
                        "[{\"name\":\"sourcePattern\",\"type\":\"TEXT\",\"required\":true},{\"name\":\"targetPattern\",\"type\":\"TEXT\",\"required\":true}]",
                        10),
                template(40002L, "TYPE_DECIMAL_SCALE_VALUE", "小数精度转换", MappingRuleType.TYPE_CONVERSION.name(),
                        "{\"type\":\"DECIMAL_SCALE\",\"scale\":\"${scale}\",\"roundingMode\":\"${roundingMode}\"}",
                        "[{\"name\":\"scale\",\"type\":\"NUMBER\",\"required\":true},{\"name\":\"roundingMode\",\"type\":\"SELECT\",\"required\":true,\"options\":[{\"label\":\"四舍五入\",\"value\":\"HALF_UP\"}]}]",
                        20)
        ));
        MappingRuleTemplateServiceImpl service = service(repository);

        List<MappingRuleTemplateVO> result = service.list(new MappingRuleTemplateQuery()
                .setRuleType(MappingRuleType.TYPE_CONVERSION.name())
                .setStatus(true));

        assertThat(result)
                .extracting(MappingRuleTemplateVO::getTemplateCode)
                .containsExactly("TYPE_DATE_FORMAT_VALUE", "TYPE_DECIMAL_SCALE_VALUE");
    }

    @Test
    void pageReturnsTemplatePage() {
        MappingRuleTemplateRepository repository = mock(MappingRuleTemplateRepository.class);
        Page<MappingRuleTemplate> resultPage = new Page<MappingRuleTemplate>(2, 10, 21)
                .setRecords(List.of(
                        template(10001L, "DEFAULT_STATIC_VALUE", "静态默认值", MappingRuleType.DEFAULT.name(),
                                "{\"type\":\"STATIC\",\"value\":\"${value}\"}",
                                "[{\"name\":\"value\",\"type\":\"TEXT\",\"required\":true}]",
                                10)
                ));
        when(repository.page(any(Page.class), any(Wrapper.class))).thenReturn(resultPage);
        MappingRuleTemplateServiceImpl service = service(repository);

        Page<MappingRuleTemplateVO> result = service.page(new Page<>(2, 10), new MappingRuleTemplateQuery()
                .setRuleType(MappingRuleType.DEFAULT.name())
                .setStatus(true));

        assertThat(result.getCurrent()).isEqualTo(2);
        assertThat(result.getSize()).isEqualTo(10);
        assertThat(result.getTotal()).isEqualTo(21);
        assertThat(result.getRecords())
                .extracting(MappingRuleTemplateVO::getTemplateCode)
                .containsExactly("DEFAULT_STATIC_VALUE");
        verify(repository).page(any(Page.class), any(Wrapper.class));
    }

    @Test
    void getByTemplateCodeReturnsComposeTemplate() {
        MappingRuleTemplateRepository repository = mock(MappingRuleTemplateRepository.class);
        when(repository.getOne(any(Wrapper.class))).thenReturn(template(30001L, "COMPOSE_SEPARATOR_VALUE",
                "按分隔符合成字段",
                MappingRuleType.COMPOSE.name(),
                "{\"type\":\"TEMPLATE\",\"sourceFieldPaths\":[\"${sourceFieldPaths}\"],\"separator\":\"${separator}\"}",
                "[{\"name\":\"sourceFieldPaths\",\"type\":\"SOURCE_FIELD_PATHS\",\"required\":true},{\"name\":\"separator\",\"type\":\"TEXT\",\"required\":true}]",
                        10));
        MappingRuleTemplateServiceImpl service = service(repository);

        MappingRuleTemplateVO result = service.getByTemplateCode("COMPOSE_SEPARATOR_VALUE");

        assertThat(result.getRuleType()).isEqualTo(MappingRuleType.COMPOSE.name());
        assertThat(result.getRuleConfig()).contains("${sourceFieldPaths}", "${separator}");
    }

    @Test
    void getByIdReturnsTemplateDetail() {
        MappingRuleTemplateRepository repository = mock(MappingRuleTemplateRepository.class);
        when(repository.getById(10001L)).thenReturn(template(10001L, "DEFAULT_STATIC_VALUE",
                "静态默认值",
                MappingRuleType.DEFAULT.name(),
                "{\"type\":\"STATIC\",\"value\":\"${value}\"}",
                "[{\"name\":\"value\",\"type\":\"TEXT\",\"required\":true}]",
                20));
        MappingRuleTemplateServiceImpl service = service(repository);

        MappingRuleTemplateVO result = service.getById(10001L);

        assertThat(result.getTemplateCode()).isEqualTo("DEFAULT_STATIC_VALUE");
        assertThat(result.getRuleType()).isEqualTo(MappingRuleType.DEFAULT.name());
    }

    @Test
    void listSkeletonsReturnsServerDefinedRuleSkeletons() {
        MappingRuleTemplateServiceImpl service = service(mock(MappingRuleTemplateRepository.class));

        List<MappingRuleSkeletonVO> result = service.listSkeletons();

        assertThat(result)
                .extracting(MappingRuleSkeletonVO::getRuleType)
                .containsExactly(
                        MappingRuleType.DEFAULT.name(),
                        MappingRuleType.CONDITION.name(),
                        MappingRuleType.COMPOSE.name(),
                        MappingRuleType.TYPE_CONVERSION.name()
                );
        assertThat(result)
                .filteredOn(item -> MappingRuleType.CONDITION.name().equals(item.getRuleType()))
                .first()
                .satisfies(item -> assertThat(item.getSubtypes())
                        .extracting(MappingRuleSkeletonVO.Subtype::getValue)
                        .contains("EQ", "NE", "IN", "NOT_IN", "EMPTY", "NOT_EMPTY"));
    }

    @Test
    void listSkeletonsUsesDeclaredComponentsAndParamSpecs() {
        MappingRuleTemplateServiceImpl service = service(mock(MappingRuleTemplateRepository.class));
        List<String> components = Stream.of(MappingRuleSkeletonComponent.values())
                .map(MappingRuleSkeletonComponent::value)
                .toList();
        Set<String> paramNames = new MappingRuleSkeletonProvider().paramSpecs().keySet();

        List<MappingRuleSkeletonVO> result = service.listSkeletons();

        assertThat(result.stream()
                .flatMap(item -> item.getSubtypes().stream())
                .flatMap(item -> item.getFields().stream())
                .map(MappingRuleSkeletonVO.Field::getComponent)
                .collect(Collectors.toList()))
                .allMatch(components::contains);
        assertThat(result.stream()
                .flatMap(item -> item.getSubtypes().stream())
                .flatMap(item -> item.getFields().stream())
                .map(MappingRuleSkeletonVO.Field::getPlaceholder)
                .filter(Objects::nonNull)
                .map(item -> item.replaceAll("^\\$\\{(.+)}$", "$1"))
                .filter(item -> !"leftPath".equals(item))
                .collect(Collectors.toList()))
                .allMatch(paramNames::contains);
    }

    @Test
    void listMappingModesReturnsEnumCapabilities() {
        MappingRuleTemplateServiceImpl service = service(mock(MappingRuleTemplateRepository.class));

        List<MappingModeVO> result = service.listMappingModes();

        assertThat(result)
                .extracting(MappingModeVO::getCode)
                .containsExactly(
                        MappingModeEnum.SOURCE_VALUE.getCode(),
                        MappingModeEnum.STATIC_VALUE.getCode(),
                        MappingModeEnum.VALUE_MAPPING.getCode(),
                        MappingModeEnum.ADVANCED.getCode()
                );
        assertMappingModeVO(result.get(0), MappingModeEnum.SOURCE_VALUE);
        assertMappingModeVO(result.get(1), MappingModeEnum.STATIC_VALUE);
        assertMappingModeVO(result.get(2), MappingModeEnum.VALUE_MAPPING);
        assertMappingModeVO(result.get(3), MappingModeEnum.ADVANCED);
    }

    @Test
    void updateStatusValidatesTemplateWhenEnabling() {
        MappingRuleTemplateRepository repository = mock(MappingRuleTemplateRepository.class);
        when(repository.getById(10001L)).thenReturn(template(10001L, "DEFAULT_STATIC_VALUE",
                "静态默认值",
                MappingRuleType.DEFAULT.name(),
                "{\"type\":\"STATIC\",\"value\":\"${value}\"}",
                "[{\"name\":\"value\",\"type\":\"TEXT\",\"required\":true}]",
                20));
        when(repository.updateById(any(MappingRuleTemplate.class))).thenReturn(true);
        MappingRuleTemplateServiceImpl service = service(repository);

        boolean result = service.updateStatus(10001L, true);

        assertThat(result).isTrue();
        verify(repository).updateById(any(MappingRuleTemplate.class));
    }

    @Test
    void saveValidatesTemplateAndPersistsDefaults() {
        MappingRuleTemplateRepository repository = mock(MappingRuleTemplateRepository.class);
        when(repository.save(any(MappingRuleTemplate.class))).thenReturn(true);
        MappingRuleTemplateServiceImpl service = service(repository);

        boolean result = service.save(new MappingRuleTemplateSaveDTO()
                .setTemplateCode("CONDITION_SOURCE_NOT_EMPTY")
                .setTemplateName("源字段非空")
                .setRuleType(MappingRuleType.CONDITION.name())
                .setRuleConfig("{\"leftPath\":\"${sourceFieldPath}\",\"operator\":\"NOT_EMPTY\"}")
                .setTemplateParams("[{\"name\":\"sourceFieldPath\",\"label\":\"条件源字段\",\"type\":\"SOURCE_FIELD_PATH\",\"required\":true}]"));

        assertThat(result).isTrue();
        verify(repository).save(any(MappingRuleTemplate.class));
    }

    @Test
    void updateRejectsDuplicateTemplateCode() {
        MappingRuleTemplateRepository repository = mock(MappingRuleTemplateRepository.class);
        when(repository.getById(10001L)).thenReturn(template(10001L, "DEFAULT_STATIC_VALUE",
                "静态默认值",
                MappingRuleType.DEFAULT.name(),
                "{\"type\":\"STATIC\",\"value\":\"${value}\"}",
                "[{\"name\":\"value\",\"type\":\"TEXT\",\"required\":true}]",
                20));
        when(repository.getOne(any(Wrapper.class))).thenReturn(template(10002L, "DEFAULT_STATIC_VALUE",
                "静态默认值",
                MappingRuleType.DEFAULT.name(),
                "{\"type\":\"STATIC\",\"value\":\"${value}\"}",
                "[{\"name\":\"value\",\"type\":\"TEXT\",\"required\":true}]",
                20));
        MappingRuleTemplateServiceImpl service = service(repository);

        assertThatThrownBy(() -> service.updateById(new MappingRuleTemplateUpdateDTO()
                .setId(10001L)
                .setTemplateCode("DEFAULT_STATIC_VALUE")
                .setTemplateName("静态默认值")
                .setRuleType(MappingRuleType.DEFAULT.name())
                .setRuleConfig("{\"type\":\"STATIC\",\"value\":\"${value}\"}")
                .setTemplateParams("[{\"name\":\"value\",\"label\":\"默认值\",\"type\":\"TEXT\",\"required\":true}]")))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("模板编码已存在");
    }

    @Test
    void listRejectsUnsupportedRuleType() {
        MappingRuleTemplateRepository repository = mock(MappingRuleTemplateRepository.class);
        MappingRuleTemplateServiceImpl service = service(repository);

        assertThatThrownBy(() -> service.list(new MappingRuleTemplateQuery().setRuleType("UNKNOWN")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("不支持的映射规则类型");
    }

    @Test
    void validateTemplateRejectsSelectParamWithoutOptions() {
        MappingRuleTemplateValidator validator = new MappingRuleTemplateValidator();
        MappingRuleTemplate template = template(40004L, "TYPE_NUMBER_NORMALIZE_VALUE", "数字类型转换",
                MappingRuleType.TYPE_CONVERSION.name(),
                "{\"type\":\"NUMBER_NORMALIZE\",\"numberType\":\"${numberType}\"}",
                "[{\"name\":\"numberType\",\"type\":\"SELECT\",\"required\":true}]",
                40);

        assertThatThrownBy(() -> validator.validateTemplate(template))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("必须配置选项");
    }

    @Test
    void validateTemplateRejectsUnsupportedRuleConfigField() {
        MappingRuleTemplateValidator validator = new MappingRuleTemplateValidator();
        MappingRuleTemplate template = template(20002L, "CONDITION_SOURCE_NOT_EMPTY", "源字段非空",
                MappingRuleType.CONDITION.name(),
                "{\"leftPath\":\"${sourceFieldPath}\",\"operator\":\"NOT_EMPTY\",\"rightValue\":\"PAID\"}",
                "[{\"name\":\"sourceFieldPath\",\"type\":\"SOURCE_FIELD_PATH\",\"required\":true}]",
                20);

        assertThatThrownBy(() -> validator.validateTemplate(template))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("不支持的规则配置字段：rightValue");
    }

    @Test
    void validateTemplateRejectsMissingRuleConfigField() {
        MappingRuleTemplateValidator validator = new MappingRuleTemplateValidator();
        MappingRuleTemplate template = template(40002L, "TYPE_DECIMAL_SCALE_VALUE", "小数精度转换",
                MappingRuleType.TYPE_CONVERSION.name(),
                "{\"type\":\"DECIMAL_SCALE\",\"scale\":\"${scale}\"}",
                "[{\"name\":\"scale\",\"type\":\"NUMBER\",\"required\":true}]",
                20);

        assertThatThrownBy(() -> validator.validateTemplate(template))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("规则配置缺少必填字段：roundingMode");
    }

    @Test
    void validateTemplateAcceptsDefaultAndNotEmptyTemplates() {
        MappingRuleTemplateValidator validator = new MappingRuleTemplateValidator();

        assertThatCode(() -> validator.validateTemplate(template(10001L, "DEFAULT_STATIC_VALUE", "静态默认值",
                MappingRuleType.DEFAULT.name(),
                "{\"type\":\"STATIC\",\"value\":\"${value}\"}",
                "[{\"name\":\"value\",\"label\":\"默认值\",\"type\":\"TEXT\",\"required\":true}]",
                10))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateTemplate(template(10002L, "DEFAULT_CONFIG_VALUE", "配置默认值",
                MappingRuleType.DEFAULT.name(),
                "{\"type\":\"CONFIG\",\"key\":\"${key}\"}",
                "[{\"name\":\"key\",\"label\":\"配置键\",\"type\":\"TEXT\",\"required\":true}]",
                20))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateTemplate(template(10003L, "DEFAULT_EXPRESSION_VALUE", "表达式默认值",
                MappingRuleType.DEFAULT.name(),
                "{\"type\":\"EXPRESSION\",\"expression\":\"${expression}\"}",
                "[{\"name\":\"expression\",\"label\":\"默认值表达式\",\"type\":\"EXPRESSION\",\"required\":true}]",
                30))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateTemplate(template(20002L, "CONDITION_SOURCE_NOT_EMPTY", "源字段非空",
                MappingRuleType.CONDITION.name(),
                "{\"leftPath\":\"${sourceFieldPath}\",\"operator\":\"NOT_EMPTY\"}",
                "[{\"name\":\"sourceFieldPath\",\"label\":\"条件源字段\",\"type\":\"SOURCE_FIELD_PATH\",\"required\":true}]",
                20))).doesNotThrowAnyException();
    }

    private MappingRuleTemplateServiceImpl service(MappingRuleTemplateRepository repository) {
        return new MappingRuleTemplateServiceImpl(repository, new MappingRuleTemplateValidator(), new MappingRuleSkeletonProvider());
    }

    private void assertMappingModeVO(MappingModeVO actual, MappingModeEnum expected) {
        MappingModeCapability capability = expected.getCapability();
        assertThat(actual.getCode()).isEqualTo(expected.getCode());
        assertThat(actual.getLabel()).isEqualTo(expected.getMessage());
        assertThat(actual.getCapability().isSourceValue()).isEqualTo(capability.sourceValue());
        assertThat(actual.getCapability().isStaticValue()).isEqualTo(capability.staticValue());
        assertThat(actual.getCapability().isValueMapping()).isEqualTo(capability.valueMapping());
        assertThat(actual.getCapability().isDefaultRule()).isEqualTo(capability.defaultRule());
        assertThat(actual.getCapability().isConditionRule()).isEqualTo(capability.conditionRule());
        assertThat(actual.getCapability().isComposeRule()).isEqualTo(capability.composeRule());
        assertThat(actual.getCapability().isTypeConversionRule()).isEqualTo(capability.typeConversionRule());
        assertThat(actual.getSupportedRuleTypes())
                .containsExactlyInAnyOrderElementsOf(capability.supportedRuleTypes().stream()
                        .map(Enum::name)
                        .toList());
    }

    private MappingRuleTemplate template(Long id,
                                         String templateCode,
                                         String templateName,
                                         String ruleType,
                                         String ruleConfig,
                                         String templateParams,
                                         Integer sort) {
        return new MappingRuleTemplate()
                .setId(id)
                .setTemplateCode(templateCode)
                .setTemplateName(templateName)
                .setRuleType(ruleType)
                .setRuleConfig(ruleConfig)
                .setTemplateParams(templateParams)
                .setSort(sort)
                .setStatus(true);
    }
}
