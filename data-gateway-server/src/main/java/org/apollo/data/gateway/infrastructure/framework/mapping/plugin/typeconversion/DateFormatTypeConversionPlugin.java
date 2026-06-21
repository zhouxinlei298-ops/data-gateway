package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion;

import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionType;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;

/**
 * <p>
 * 日期格式转换插件。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Component
public class DateFormatTypeConversionPlugin extends AbstractTypeConversionPlugin {

    /**
     * 判断该插件是否支持指定类型转换规则。
     *
     * @param rule 类型转换规则
     * @return 转换类型为 DATE_FORMAT 时返回 true
     */
    @Override
    public boolean supports(TypeConversionRule rule) {
        return rule != null && rule.getType() == TypeConversionType.DATE_FORMAT;
    }

    /**
     * 将单个日期源值按规则声明的格式转换为目标日期文本。
     *
     * @param value   单个源值
     * @param context 当前映射执行上下文
     * @param step    当前目标字段的编译后映射步骤
     * @return 目标格式日期字符串或 null
     */
    @Override
    protected Object convertSingle(Object value, MappingExecutionContext context, MappingFieldStep step) {
        if (value == null) {
            return null;
        }
        TypeConversionRule rule = step.getTypeConversionRule();
        DateTimeFormatter targetFormatter = DateTimeFormatter.ofPattern(rule.getTargetPattern());
        if (value instanceof LocalDateTime localDateTime) {
            return targetFormatter.format(localDateTime);
        }
        if (value instanceof LocalDate localDate) {
            return targetFormatter.format(localDate);
        }
        DateTimeFormatter sourceFormatter = DateTimeFormatter.ofPattern(rule.getSourcePattern());
        String text = String.valueOf(value);
        TemporalAccessor parsed = sourceFormatter.parseBest(text, LocalDateTime::from, LocalDate::from);
        return targetFormatter.format(parsed);
    }
}
