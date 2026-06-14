package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion;

import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionType;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAccessor;
import java.time.format.DateTimeFormatter;

/**
 * 日期格式转换插件。
 */
@Component
public class DateFormatTypeConversionPlugin extends AbstractTypeConversionPlugin {

    @Override
    public boolean supports(TypeConversionRule rule) {
        return rule != null && rule.getType() == TypeConversionType.DATE_FORMAT;
    }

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
