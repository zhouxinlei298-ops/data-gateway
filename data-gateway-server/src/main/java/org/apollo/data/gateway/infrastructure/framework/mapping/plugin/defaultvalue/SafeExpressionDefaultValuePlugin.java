package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.defaultvalue;

import org.apollo.data.gateway.infrastructure.framework.mapping.DefaultValueRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.DefaultValueType;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 白名单表达式默认值插件。
 * <p>
 * 不使用 SpEL，仅支持明确允许的轻量表达式。
 */
@Component
public class SafeExpressionDefaultValuePlugin implements DefaultValuePlugin {

    private static final Pattern NOW_PATTERN = Pattern.compile("^now\\('([^']+)'\\)$");
    private static final String UUID_EXPRESSION = "uuid()";

    private final Clock clock;

    public SafeExpressionDefaultValuePlugin() {
        this(Clock.systemDefaultZone());
    }

    public SafeExpressionDefaultValuePlugin(Clock clock) {
        this.clock = clock;
    }

    @Override
    public boolean supports(DefaultValueRule rule) {
        return rule != null && rule.getType() == DefaultValueType.EXPRESSION;
    }

    @Override
    public Object provide(MappingExecutionContext context, MappingFieldStep step) {
        String expression = step.getDefaultValueRule().getExpression();
        if (UUID_EXPRESSION.equals(expression)) {
            return UUID.randomUUID().toString();
        }
        Matcher matcher = NOW_PATTERN.matcher(expression == null ? "" : expression);
        if (matcher.matches()) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern(matcher.group(1));
            return LocalDateTime.now(clock).format(formatter);
        }
        throw new IllegalArgumentException("不支持的默认值表达式: " + expression);
    }
}
