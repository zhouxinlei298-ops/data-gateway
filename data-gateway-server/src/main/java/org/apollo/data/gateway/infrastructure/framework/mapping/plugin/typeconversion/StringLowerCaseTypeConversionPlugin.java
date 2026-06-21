package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion;

import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionType;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * <p>
 * 字符串小写转换插件。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Component
public class StringLowerCaseTypeConversionPlugin extends AbstractTypeConversionPlugin {

    /**
     * 判断该插件是否支持指定类型转换规则。
     *
     * @param rule 类型转换规则
     * @return 转换类型为 STRING_LOWER_CASE 时返回 true
     */
    @Override
    public boolean supports(TypeConversionRule rule) {
        return rule != null && rule.getType() == TypeConversionType.STRING_LOWER_CASE;
    }

    /**
     * 将单个源值转换为小写字符串。
     *
     * @param value   单个源值
     * @param context 当前映射执行上下文
     * @param step    当前目标字段的编译后映射步骤
     * @return 小写字符串或 null
     */
    @Override
    protected Object convertSingle(Object value, MappingExecutionContext context, MappingFieldStep step) {
        return value == null ? null : String.valueOf(value).toLowerCase(Locale.ROOT);
    }
}
