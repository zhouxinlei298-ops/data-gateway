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
 * <p>
 * 白名单表达式默认值插件。
 * 不使用 SpEL，仅支持明确允许的轻量表达式。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Component
public class SafeExpressionDefaultValuePlugin implements DefaultValuePlugin {

    private static final Pattern NOW_PATTERN = Pattern.compile("^now\\('([^']+)'\\)$");
    private static final String UUID_EXPRESSION = "uuid()";

    private final Clock clock;

    /**
     * 创建使用系统时钟的白名单表达式默认值插件。
     */
    public SafeExpressionDefaultValuePlugin() {
        this(Clock.systemDefaultZone());
    }

    /**
     * 创建白名单表达式默认值插件。
     *
     * @param clock 计算 now 表达式时使用的时钟
     */
    public SafeExpressionDefaultValuePlugin(Clock clock) {
        this.clock = clock;
    }

    /**
     * 判断该插件是否支持指定默认值规则。
     *
     * @param rule 默认值规则
     * @return 默认值类型为 EXPRESSION 时返回 true
     */
    @Override
    public boolean supports(DefaultValueRule rule) {
        return rule != null && rule.getType() == DefaultValueType.EXPRESSION;
    }

    /**
     * 执行白名单表达式并返回默认值。
     *
     * @param context 当前映射执行上下文
     * @param step    当前目标字段的编译后映射步骤
     * @return 表达式求值结果
     * @throws IllegalArgumentException 当表达式不在白名单中时抛出
     */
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
