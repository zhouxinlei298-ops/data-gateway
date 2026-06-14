package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion;

import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleRoundingMode;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * <p>
 * 小数精度转换插件。
 * </p>
 * @author zhouxinlei
 * @since 2026-06-14 11:08:15
 * @version 1.0
 */
@Component
public class DecimalScaleTypeConversionPlugin extends AbstractTypeConversionPlugin {

    /**
     * 判断该插件是否支持指定类型转换规则。
     *
     * @param rule 类型转换规则
     * @return 转换类型为 DECIMAL_SCALE 时返回 true
     */
    @Override
    public boolean supports(TypeConversionRule rule) {
        return rule != null && rule.getType() == TypeConversionType.DECIMAL_SCALE;
    }

    /**
     * 将单个数值源值按规则声明的小数位和舍入方式处理。
     *
     * @param value   单个源值
     * @param context 当前映射执行上下文
     * @param step    当前目标字段的编译后映射步骤
     * @return 处理后的小数值或 null
     */
    @Override
    protected Object convertSingle(Object value, MappingExecutionContext context, MappingFieldStep step) {
        if (value == null) {
            return null;
        }
        TypeConversionRule rule = step.getTypeConversionRule();
        int scale = rule.getScale() == null ? 2 : rule.getScale();
        return new BigDecimal(String.valueOf(value))
                .setScale(scale, MappingRuleRoundingMode.fromName(rule.getRoundingMode()).roundingMode());
    }
}
