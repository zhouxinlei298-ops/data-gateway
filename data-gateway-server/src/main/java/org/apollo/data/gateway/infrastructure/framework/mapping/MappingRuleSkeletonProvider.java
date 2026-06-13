package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleSkeletonVO;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * 映射规则骨架定义提供器。
 *
 * <p>这里是规则模板“骨架”的唯一声明点：新增一种骨架时，优先在本类补充子类型、字段、参数规格和选项。
 * 字段名本身不使用枚举约束，因为字段名属于具体骨架配置，新增字段时应保持配置式扩展；
 * 需要枚举化的是跨前后端协议能力，例如规则类型、子类型、前端组件、模板参数类型、默认策略和固定下拉选项值。</p>
 *
 * <p>字段 placeholder 使用 {@code ${paramName}} 时，{@code paramName} 会被 {@link MappingRuleTemplateParamResolver}
 * 识别为模板参数，并从 {@link #paramSpecs()} 中读取标签、类型、默认策略与选项。</p>
 */
@Component
public class MappingRuleSkeletonProvider {

    static final String FIELD_TYPE = "type";
    static final String FIELD_LEFT_PATH = "leftPath";
    static final String PARAM_SOURCE_FIELD_PATH = "sourceFieldPath";
    static final String PARAM_SOURCE_FIELD_PATHS = "sourceFieldPaths";
    static final String PARAM_SEPARATOR = "separator";
    static final String PARAM_RIGHT_VALUE = "rightValue";
    static final String PARAM_TEMPLATE = "template";
    static final String PARAM_VALUE = "value";
    static final String PARAM_KEY = "key";
    static final String PARAM_EXPRESSION = "expression";
    static final String PARAM_SOURCE_PATTERN = "sourcePattern";
    static final String PARAM_TARGET_PATTERN = "targetPattern";
    static final String PARAM_SCALE = "scale";
    static final String PARAM_ROUNDING_MODE = "roundingMode";
    static final String PARAM_TRUE_VALUES = "trueValues";
    static final String PARAM_FALSE_VALUES = "falseValues";
    static final String PARAM_NUMBER_TYPE = "numberType";

    private static final List<MappingRuleSkeletonVO.Option> ROUNDING_MODE_OPTIONS = List.of(
            Arrays.stream(MappingRuleRoundingMode.values())
                    .map(item -> option(item.label(), item.name()))
                    .toArray(MappingRuleSkeletonVO.Option[]::new));

    private static final List<MappingRuleSkeletonVO.Option> NUMBER_TYPE_OPTIONS = List.of(
            Arrays.stream(MappingRuleNumberType.values())
                    .map(item -> option(item.label(), item.name()))
                    .toArray(MappingRuleSkeletonVO.Option[]::new));

    public List<MappingRuleSkeletonVO> list() {
        return List.of(defaultSkeleton(), conditionSkeleton(), composeSkeleton(), typeConversionSkeleton());
    }

    public Optional<ParamSpec> findParamSpec(String name) {
        return Optional.ofNullable(paramSpecs().get(name));
    }

    public Map<String, ParamSpec> paramSpecs() {
        Map<String, ParamSpec> specs = new LinkedHashMap<>();
        put(specs, PARAM_SOURCE_FIELD_PATH, "条件源字段", MappingRuleTemplateParamType.SOURCE_FIELD_PATH,
                "请选择条件源字段", MappingRuleTemplateDefaultStrategy.CURRENT_SOURCE_FIELD, null);
        put(specs, PARAM_SOURCE_FIELD_PATHS, "合成源字段", MappingRuleTemplateParamType.SOURCE_FIELD_PATHS,
                "请选择合成源字段", null, null);
        put(specs, PARAM_SEPARATOR, "分隔符", MappingRuleTemplateParamType.TEXT,
                "例如 .、-、/、空格", null, null);
        put(specs, PARAM_RIGHT_VALUE, "比较值", MappingRuleTemplateParamType.TEXT,
                "请输入比较值", null, null);
        put(specs, PARAM_TEMPLATE, "合成模板", MappingRuleTemplateParamType.TEXT,
                "例如 ${firstName}-${lastName}", null, null);
        put(specs, PARAM_VALUE, "默认值", MappingRuleTemplateParamType.TEXT,
                "请输入默认值", null, null);
        put(specs, PARAM_KEY, "配置键", MappingRuleTemplateParamType.TEXT,
                "请输入配置键", null, null);
        put(specs, PARAM_EXPRESSION, "默认值表达式", MappingRuleTemplateParamType.EXPRESSION,
                "请输入默认值表达式", null, null);
        put(specs, PARAM_SOURCE_PATTERN, "源日期格式", MappingRuleTemplateParamType.TEXT,
                "例如 yyyyMMdd", null, null);
        put(specs, PARAM_TARGET_PATTERN, "目标日期格式", MappingRuleTemplateParamType.TEXT,
                "例如 yyyy-MM-dd", null, null);
        put(specs, PARAM_SCALE, "小数位数", MappingRuleTemplateParamType.NUMBER,
                "请输入小数位数", null, null);
        put(specs, PARAM_ROUNDING_MODE, "舍入模式", MappingRuleTemplateParamType.SELECT,
                "请选择舍入模式", null, ROUNDING_MODE_OPTIONS);
        put(specs, PARAM_TRUE_VALUES, "真值集合", MappingRuleTemplateParamType.TEXT_ARRAY,
                "输入后回车添加，例如 true、Y、1", null, null);
        put(specs, PARAM_FALSE_VALUES, "假值集合", MappingRuleTemplateParamType.TEXT_ARRAY,
                "输入后回车添加，例如 false、N、0", null, null);
        put(specs, PARAM_NUMBER_TYPE, "数字类型", MappingRuleTemplateParamType.SELECT,
                "请选择数字类型", null, NUMBER_TYPE_OPTIONS);
        return specs;
    }

    public Optional<RuleConfigSpec> findRuleConfigSpec(String ruleType, String subtype) {
        return Optional.ofNullable(ruleConfigSpecs().get(specKey(ruleType, subtype)));
    }

    public boolean isTemplateParamResolved(String name, MappingRuleConfig ruleConfig) {
        return switch (name) {
            case PARAM_SOURCE_FIELD_PATH, FIELD_LEFT_PATH -> ruleConfig.getConditionRule() != null
                    && hasText(ruleConfig.getConditionRule().getLeftPath())
                    && !placeholder(PARAM_SOURCE_FIELD_PATH).equals(ruleConfig.getConditionRule().getLeftPath());
            case PARAM_RIGHT_VALUE -> ruleConfig.getConditionRule() != null
                    && hasText(ruleConfig.getConditionRule().getRightValue());
            case PARAM_SOURCE_FIELD_PATHS -> ruleConfig.getComposeRule() != null
                    && CollectionUtils.isNotEmpty(ruleConfig.getComposeRule().getSourceFieldPaths())
                    && ruleConfig.getComposeRule().getSourceFieldPaths().stream()
                    .allMatch(value -> hasText(value) && !placeholder(PARAM_SOURCE_FIELD_PATHS).equals(value));
            case PARAM_SEPARATOR -> ruleConfig.getComposeRule() != null
                    && ruleConfig.getComposeRule().getSeparator() != null;
            case PARAM_TEMPLATE -> ruleConfig.getComposeRule() != null
                    && hasText(ruleConfig.getComposeRule().getTemplate());
            case PARAM_VALUE -> ruleConfig.getDefaultValueRule() != null
                    && ruleConfig.getDefaultValueRule().getValue() != null;
            case PARAM_KEY -> ruleConfig.getDefaultValueRule() != null
                    && hasText(ruleConfig.getDefaultValueRule().getKey());
            case PARAM_EXPRESSION -> ruleConfig.getDefaultValueRule() != null
                    && hasText(ruleConfig.getDefaultValueRule().getExpression());
            case PARAM_SOURCE_PATTERN -> ruleConfig.getTypeConversionRule() != null
                    && hasText(ruleConfig.getTypeConversionRule().getSourcePattern());
            case PARAM_TARGET_PATTERN -> ruleConfig.getTypeConversionRule() != null
                    && hasText(ruleConfig.getTypeConversionRule().getTargetPattern());
            case PARAM_SCALE -> ruleConfig.getTypeConversionRule() != null
                    && ruleConfig.getTypeConversionRule().getScale() != null;
            case PARAM_ROUNDING_MODE -> ruleConfig.getTypeConversionRule() != null
                    && hasText(ruleConfig.getTypeConversionRule().getRoundingMode());
            case PARAM_TRUE_VALUES -> ruleConfig.getTypeConversionRule() != null
                    && CollectionUtils.isNotEmpty(ruleConfig.getTypeConversionRule().getTrueValues());
            case PARAM_FALSE_VALUES -> ruleConfig.getTypeConversionRule() != null
                    && CollectionUtils.isNotEmpty(ruleConfig.getTypeConversionRule().getFalseValues());
            case PARAM_NUMBER_TYPE -> ruleConfig.getTypeConversionRule() != null
                    && hasText(ruleConfig.getTypeConversionRule().getNumberType());
            default -> true;
        };
    }

    public Map<String, RuleConfigSpec> ruleConfigSpecs() {
        Map<String, RuleConfigSpec> specs = new LinkedHashMap<>();
        putRuleSpec(specs, MappingRuleType.DEFAULT.name(), DefaultValueType.STATIC.name(),
                List.of(FIELD_TYPE, PARAM_VALUE), List.of(FIELD_TYPE, PARAM_VALUE));
        putRuleSpec(specs, MappingRuleType.DEFAULT.name(), DefaultValueType.FIELD_MAPPING.name(),
                List.of(FIELD_TYPE, PARAM_VALUE), List.of(FIELD_TYPE, PARAM_VALUE));
        putRuleSpec(specs, MappingRuleType.DEFAULT.name(), DefaultValueType.CONFIG.name(),
                List.of(FIELD_TYPE, PARAM_KEY), List.of(FIELD_TYPE, PARAM_KEY));
        putRuleSpec(specs, MappingRuleType.DEFAULT.name(), DefaultValueType.EXPRESSION.name(),
                List.of(FIELD_TYPE, PARAM_EXPRESSION), List.of(FIELD_TYPE, PARAM_EXPRESSION));
        for (MappingConditionOperator operator : MappingConditionOperator.values()) {
            if (operator == MappingConditionOperator.EMPTY || operator == MappingConditionOperator.NOT_EMPTY) {
                putRuleSpec(specs, MappingRuleType.CONDITION.name(), operator.name(),
                        List.of(FIELD_LEFT_PATH, "operator"), List.of(FIELD_LEFT_PATH, "operator"));
            } else {
                putRuleSpec(specs, MappingRuleType.CONDITION.name(), operator.name(),
                        List.of(FIELD_LEFT_PATH, "operator", PARAM_RIGHT_VALUE), List.of(FIELD_LEFT_PATH, "operator", PARAM_RIGHT_VALUE));
            }
        }
        putRuleSpec(specs, MappingRuleType.COMPOSE.name(), ComposeRuleType.TEMPLATE.name(),
                List.of(FIELD_TYPE, PARAM_SOURCE_FIELD_PATHS, PARAM_SEPARATOR, PARAM_TEMPLATE),
                List.of(FIELD_TYPE, PARAM_SOURCE_FIELD_PATHS));
        putRuleSpec(specs, MappingRuleType.TYPE_CONVERSION.name(), TypeConversionType.DATE_FORMAT.name(),
                List.of(FIELD_TYPE, PARAM_SOURCE_PATTERN, PARAM_TARGET_PATTERN),
                List.of(FIELD_TYPE, PARAM_SOURCE_PATTERN, PARAM_TARGET_PATTERN));
        putRuleSpec(specs, MappingRuleType.TYPE_CONVERSION.name(), TypeConversionType.DECIMAL_SCALE.name(),
                List.of(FIELD_TYPE, PARAM_SCALE, PARAM_ROUNDING_MODE),
                List.of(FIELD_TYPE, PARAM_SCALE, PARAM_ROUNDING_MODE));
        putRuleSpec(specs, MappingRuleType.TYPE_CONVERSION.name(), TypeConversionType.BOOLEAN_NORMALIZE.name(),
                List.of(FIELD_TYPE, PARAM_TRUE_VALUES, PARAM_FALSE_VALUES),
                List.of(FIELD_TYPE, PARAM_TRUE_VALUES, PARAM_FALSE_VALUES));
        putRuleSpec(specs, MappingRuleType.TYPE_CONVERSION.name(), TypeConversionType.NUMBER_NORMALIZE.name(),
                List.of(FIELD_TYPE, PARAM_NUMBER_TYPE), List.of(FIELD_TYPE, PARAM_NUMBER_TYPE));
        return specs;
    }

    private MappingRuleSkeletonVO defaultSkeleton() {
        return new MappingRuleSkeletonVO()
                .setRuleType(MappingRuleType.DEFAULT.name())
                .setTypeField(FIELD_TYPE)
                .setTypeLabel("默认值来源")
                .setSubtypes(List.of(
                        subtype(DefaultValueType.STATIC.name(), "静态值", "DefaultValueRule.type=STATIC，缺值时直接使用 value。",
                                List.of(field(PARAM_VALUE, "默认值", MappingRuleSkeletonComponent.INPUT, null, null))),
                        subtype(DefaultValueType.FIELD_MAPPING.name(), "字段映射默认值", "DefaultValueRule.type=FIELD_MAPPING，用于兼容字段映射 defaultValue。",
                                List.of(field(PARAM_VALUE, "字段默认值", MappingRuleSkeletonComponent.INPUT, null, null))),
                        subtype(DefaultValueType.CONFIG.name(), "配置默认值", "DefaultValueRule.type=CONFIG，通过受控配置 key 读取默认值。",
                                List.of(field(PARAM_KEY, "配置键", MappingRuleSkeletonComponent.INPUT, null, null))),
                        subtype(DefaultValueType.EXPRESSION.name(), "表达式默认值", "DefaultValueRule.type=EXPRESSION，使用后端白名单表达式。",
                                List.of(field(PARAM_EXPRESSION, "表达式", MappingRuleSkeletonComponent.TEXTAREA, null, null)))
                ));
    }

    private MappingRuleSkeletonVO conditionSkeleton() {
        return new MappingRuleSkeletonVO()
                .setRuleType(MappingRuleType.CONDITION.name())
                .setTypeLabel("条件结构")
                .setSubtypes(List.of(
                        conditionSubtype(MappingConditionOperator.EQ, "源字段等于固定值", "MappingConditionRule.operator=EQ，需要 leftPath 和 rightValue。", "比较值", null),
                        conditionSubtype(MappingConditionOperator.NE, "源字段不等于固定值", "MappingConditionRule.operator=NE，需要 leftPath 和 rightValue。", "比较值", null),
                        conditionSubtype(MappingConditionOperator.IN, "源字段在候选集合中", "MappingConditionRule.operator=IN，rightValue 使用逗号分隔候选值。", "候选值集合", "多个候选值使用英文逗号分隔，例如 PAID,PENDING。"),
                        conditionSubtype(MappingConditionOperator.NOT_IN, "源字段不在候选集合中", "MappingConditionRule.operator=NOT_IN，rightValue 使用逗号分隔候选值。", "候选值集合", "多个候选值使用英文逗号分隔，例如 PAID,PENDING。"),
                        conditionSubtype(MappingConditionOperator.CONTAINS, "源字段包含固定值", "MappingConditionRule.operator=CONTAINS，需要 leftPath 和 rightValue。", "包含值", null),
                        conditionSubtype(MappingConditionOperator.NOT_CONTAINS, "源字段不包含固定值", "MappingConditionRule.operator=NOT_CONTAINS，需要 leftPath 和 rightValue。", "包含值", null),
                        conditionSubtype(MappingConditionOperator.STARTS_WITH, "源字段以前缀开头", "MappingConditionRule.operator=STARTS_WITH，需要 leftPath 和 rightValue。", "前缀值", null),
                        conditionSubtype(MappingConditionOperator.ENDS_WITH, "源字段以后缀结尾", "MappingConditionRule.operator=ENDS_WITH，需要 leftPath 和 rightValue。", "后缀值", null),
                        subtype(MappingConditionOperator.EMPTY.name(), "源字段为空", "MappingConditionRule.operator=EMPTY，只需要 leftPath。",
                                List.of(field(FIELD_LEFT_PATH, "左侧源字段路径", MappingRuleSkeletonComponent.INPUT,
                                        placeholder(PARAM_SOURCE_FIELD_PATH), null, null))),
                        subtype(MappingConditionOperator.NOT_EMPTY.name(), "源字段非空", "MappingConditionRule.operator=NOT_EMPTY，只需要 leftPath。",
                                List.of(field(FIELD_LEFT_PATH, "左侧源字段路径", MappingRuleSkeletonComponent.INPUT,
                                        placeholder(PARAM_SOURCE_FIELD_PATH), null, null)))
                ));
    }

    private MappingRuleSkeletonVO composeSkeleton() {
        return new MappingRuleSkeletonVO()
                .setRuleType(MappingRuleType.COMPOSE.name())
                .setTypeField(FIELD_TYPE)
                .setTypeLabel("合成方式")
                .setSubtypes(List.of(
                        subtype(ComposeRuleType.TEMPLATE.name(), "模板合成", "ComposeRule.type=TEMPLATE，通过 sourceFieldPaths 读取源值后渲染 template。",
                                List.of(
                                        field(PARAM_SOURCE_FIELD_PATHS, "合成源字段路径", MappingRuleSkeletonComponent.TAGS,
                                                "模板参数中会渲染为源字段多选；JSON 中保持数组结构。", null),
                                        field(PARAM_SEPARATOR, "分隔符", MappingRuleSkeletonComponent.INPUT, null, null),
                                        field(PARAM_TEMPLATE, "合成模板", MappingRuleSkeletonComponent.TEXTAREA,
                                                "运行期合成模板支持按源字段末级名称替换，例如 ${firstName}-${lastName}。", null)
                                ))
                ));
    }

    private MappingRuleSkeletonVO typeConversionSkeleton() {
        return new MappingRuleSkeletonVO()
                .setRuleType(MappingRuleType.TYPE_CONVERSION.name())
                .setTypeField(FIELD_TYPE)
                .setTypeLabel("转换类型")
                .setSubtypes(List.of(
                        subtype(TypeConversionType.DATE_FORMAT.name(), "日期格式转换", "TypeConversionRule.type=DATE_FORMAT，需要 sourcePattern 和 targetPattern。",
                                List.of(
                                        field(PARAM_SOURCE_PATTERN, "源日期格式", MappingRuleSkeletonComponent.INPUT, null, null),
                                        field(PARAM_TARGET_PATTERN, "目标日期格式", MappingRuleSkeletonComponent.INPUT, null, null)
                                )),
                        subtype(TypeConversionType.DECIMAL_SCALE.name(), "小数精度转换", "TypeConversionRule.type=DECIMAL_SCALE，需要 scale 和 roundingMode。",
                                List.of(
                                        field(PARAM_SCALE, "小数位数", MappingRuleSkeletonComponent.INPUT, null, null),
                                        field(PARAM_ROUNDING_MODE, "舍入模式", MappingRuleSkeletonComponent.SELECT, null, ROUNDING_MODE_OPTIONS)
                                )),
                        subtype(TypeConversionType.BOOLEAN_NORMALIZE.name(), "布尔值标准化", "TypeConversionRule.type=BOOLEAN_NORMALIZE，需要 trueValues 和 falseValues。",
                                List.of(
                                        field(PARAM_TRUE_VALUES, "真值集合", MappingRuleSkeletonComponent.TAGS, null, null),
                                        field(PARAM_FALSE_VALUES, "假值集合", MappingRuleSkeletonComponent.TAGS, null, null)
                                )),
                        subtype(TypeConversionType.NUMBER_NORMALIZE.name(), "数字类型转换", "TypeConversionRule.type=NUMBER_NORMALIZE，需要 numberType。",
                                List.of(field(PARAM_NUMBER_TYPE, "数字类型", MappingRuleSkeletonComponent.SELECT, null, NUMBER_TYPE_OPTIONS)))
                ));
    }

    private MappingRuleSkeletonVO.Subtype conditionSubtype(MappingConditionOperator operator,
                                                           String label,
                                                           String description,
                                                           String rightValueLabel,
                                                           String rightValueHelp) {
        return subtype(operator.name(), label, description, List.of(
                field(FIELD_LEFT_PATH, "左侧源字段路径", MappingRuleSkeletonComponent.INPUT,
                        placeholder(PARAM_SOURCE_FIELD_PATH), null, null),
                field(PARAM_RIGHT_VALUE, rightValueLabel, MappingRuleSkeletonComponent.INPUT, rightValueHelp, null)
        ));
    }

    private static MappingRuleSkeletonVO.Subtype subtype(String value,
                                                         String label,
                                                         String description,
                                                         List<MappingRuleSkeletonVO.Field> fields) {
        return new MappingRuleSkeletonVO.Subtype()
                .setValue(value)
                .setLabel(label)
                .setDescription(description)
                .setFields(fields);
    }

    private static MappingRuleSkeletonVO.Field field(String name,
                                                     String label,
                                                     MappingRuleSkeletonComponent component,
                                                     String help,
                                                     List<MappingRuleSkeletonVO.Option> options) {
        return field(name, label, component, placeholder(name), help, options);
    }

    private static MappingRuleSkeletonVO.Field field(String name,
                                                     String label,
                                                     MappingRuleSkeletonComponent component,
                                                     String placeholder,
                                                     String help,
                                                     List<MappingRuleSkeletonVO.Option> options) {
        return new MappingRuleSkeletonVO.Field()
                .setName(name)
                .setLabel(label)
                .setComponent(component.value())
                .setPlaceholder(placeholder)
                .setHelp(help)
                .setOptions(options);
    }

    private static String placeholder(String name) {
        return "${" + name + "}";
    }

    private static void put(Map<String, ParamSpec> specs,
                            String name,
                            String label,
                            MappingRuleTemplateParamType type,
                            String placeholder,
                            MappingRuleTemplateDefaultStrategy defaultStrategy,
                            List<MappingRuleSkeletonVO.Option> options) {
        specs.put(name, new ParamSpec(name, label, type, placeholder, defaultStrategy, options));
    }

    private static void putRuleSpec(Map<String, RuleConfigSpec> specs,
                                    String ruleType,
                                    String subtype,
                                    Collection<String> allowedFields,
                                    Collection<String> requiredFields) {
        specs.put(specKey(ruleType, subtype), new RuleConfigSpec(ruleType, subtype,
                new LinkedHashSet<>(allowedFields), new LinkedHashSet<>(requiredFields)));
    }

    private static String specKey(String ruleType, String subtype) {
        return ruleType + ":" + subtype;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static MappingRuleSkeletonVO.Option option(String label, String value) {
        return new MappingRuleSkeletonVO.Option().setLabel(label).setValue(value);
    }

    public record ParamSpec(String name,
                            String label,
                            MappingRuleTemplateParamType type,
                            String placeholder,
                            MappingRuleTemplateDefaultStrategy defaultStrategy,
                            List<MappingRuleSkeletonVO.Option> options) {
    }

    public record RuleConfigSpec(String ruleType,
                                 String subtype,
                                 Set<String> allowedFields,
                                 Set<String> requiredFields) {
    }
}
