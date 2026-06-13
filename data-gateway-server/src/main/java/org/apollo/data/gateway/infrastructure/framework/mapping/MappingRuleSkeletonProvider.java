package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleSkeletonVO;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 映射规则骨架定义提供器。
 */
@Component
public class MappingRuleSkeletonProvider {

    private static final List<MappingRuleSkeletonVO.Option> ROUNDING_MODE_OPTIONS = List.of(
            option("四舍五入", "HALF_UP"),
            option("直接截断", "DOWN"),
            option("向上进位", "UP")
    );

    private static final List<MappingRuleSkeletonVO.Option> NUMBER_TYPE_OPTIONS = List.of(
            option("整数", "INTEGER"),
            option("长整数", "LONG"),
            option("小数", "DECIMAL")
    );

    public List<MappingRuleSkeletonVO> list() {
        return List.of(defaultSkeleton(), conditionSkeleton(), composeSkeleton(), typeConversionSkeleton());
    }

    private MappingRuleSkeletonVO defaultSkeleton() {
        return new MappingRuleSkeletonVO()
                .setRuleType(MappingRuleType.DEFAULT.name())
                .setTypeField("type")
                .setTypeLabel("默认值来源")
                .setSubtypes(List.of(
                        subtype(DefaultValueType.STATIC.name(), "静态值", "DefaultValueRule.type=STATIC，缺值时直接使用 value。",
                                List.of(field("value", "默认值", "input", "${value}", null, null))),
                        subtype(DefaultValueType.FIELD_MAPPING.name(), "字段映射默认值", "DefaultValueRule.type=FIELD_MAPPING，用于兼容字段映射 defaultValue。",
                                List.of(field("value", "字段默认值", "input", "${value}", null, null))),
                        subtype(DefaultValueType.CONFIG.name(), "配置默认值", "DefaultValueRule.type=CONFIG，通过受控配置 key 读取默认值。",
                                List.of(field("key", "配置键", "input", "${key}", null, null))),
                        subtype(DefaultValueType.EXPRESSION.name(), "表达式默认值", "DefaultValueRule.type=EXPRESSION，使用后端白名单表达式。",
                                List.of(field("expression", "表达式", "textarea", "${expression}", null, null)))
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
                                List.of(field("leftPath", "左侧源字段路径", "input", "${sourceFieldPath}", null, null))),
                        subtype(MappingConditionOperator.NOT_EMPTY.name(), "源字段非空", "MappingConditionRule.operator=NOT_EMPTY，只需要 leftPath。",
                                List.of(field("leftPath", "左侧源字段路径", "input", "${sourceFieldPath}", null, null)))
                ));
    }

    private MappingRuleSkeletonVO composeSkeleton() {
        return new MappingRuleSkeletonVO()
                .setRuleType(MappingRuleType.COMPOSE.name())
                .setTypeField("type")
                .setTypeLabel("合成方式")
                .setSubtypes(List.of(
                        subtype("TEMPLATE", "模板合成", "ComposeRule.type=TEMPLATE，通过 sourceFieldPaths 读取源值后渲染 template。",
                                List.of(
                                        field("sourceFieldPaths", "合成源字段路径", "tags", "${sourceFieldPaths}", "模板参数中会渲染为源字段多选；JSON 中保持数组结构。", null),
                                        field("separator", "分隔符", "input", "${separator}", null, null),
                                        field("template", "合成模板", "textarea", "${template}", "运行期合成模板支持按源字段末级名称替换，例如 ${firstName}-${lastName}。", null)
                                ))
                ));
    }

    private MappingRuleSkeletonVO typeConversionSkeleton() {
        return new MappingRuleSkeletonVO()
                .setRuleType(MappingRuleType.TYPE_CONVERSION.name())
                .setTypeField("type")
                .setTypeLabel("转换类型")
                .setSubtypes(List.of(
                        subtype(TypeConversionType.DATE_FORMAT.name(), "日期格式转换", "TypeConversionRule.type=DATE_FORMAT，需要 sourcePattern 和 targetPattern。",
                                List.of(
                                        field("sourcePattern", "源日期格式", "input", "${sourcePattern}", null, null),
                                        field("targetPattern", "目标日期格式", "input", "${targetPattern}", null, null)
                                )),
                        subtype(TypeConversionType.DECIMAL_SCALE.name(), "小数精度转换", "TypeConversionRule.type=DECIMAL_SCALE，需要 scale 和 roundingMode。",
                                List.of(
                                        field("scale", "小数位数", "input", "${scale}", null, null),
                                        field("roundingMode", "舍入模式", "select", "${roundingMode}", null, ROUNDING_MODE_OPTIONS)
                                )),
                        subtype(TypeConversionType.BOOLEAN_NORMALIZE.name(), "布尔值标准化", "TypeConversionRule.type=BOOLEAN_NORMALIZE，需要 trueValues 和 falseValues。",
                                List.of(
                                        field("trueValues", "真值集合", "tags", "${trueValues}", null, null),
                                        field("falseValues", "假值集合", "tags", "${falseValues}", null, null)
                                )),
                        subtype(TypeConversionType.NUMBER_NORMALIZE.name(), "数字类型转换", "TypeConversionRule.type=NUMBER_NORMALIZE，需要 numberType。",
                                List.of(field("numberType", "数字类型", "select", "${numberType}", null, NUMBER_TYPE_OPTIONS)))
                ));
    }

    private MappingRuleSkeletonVO.Subtype conditionSubtype(MappingConditionOperator operator,
                                                           String label,
                                                           String description,
                                                           String rightValueLabel,
                                                           String rightValueHelp) {
        return subtype(operator.name(), label, description, List.of(
                field("leftPath", "左侧源字段路径", "input", "${sourceFieldPath}", null, null),
                field("rightValue", rightValueLabel, "input", "${rightValue}", rightValueHelp, null)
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
                                                     String component,
                                                     String placeholder,
                                                     String help,
                                                     List<MappingRuleSkeletonVO.Option> options) {
        return new MappingRuleSkeletonVO.Field()
                .setName(name)
                .setLabel(label)
                .setComponent(component)
                .setPlaceholder(placeholder)
                .setHelp(help)
                .setOptions(options);
    }

    private static MappingRuleSkeletonVO.Option option(String label, String value) {
        return new MappingRuleSkeletonVO.Option().setLabel(label).setValue(value);
    }
}
