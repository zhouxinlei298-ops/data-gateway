package org.apollo.data.gateway.infrastructure.framework.mapping;

import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * <p>
 * 多源字段合成规则。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Getter
@Builder
@Jacksonized
public class ComposeRule implements Serializable {

    @Serial
    private static final long serialVersionUID = 9132572206503494997L;
    private final ComposeRuleType type;
    private final List<String> sourceFieldPaths;
    private final String separator;
    private final String template;

    public static final class Fields {

        public static final String TYPE = "type";
        public static final String SOURCE_FIELD_PATHS = "sourceFieldPaths";
        public static final String SEPARATOR = "separator";
        public static final String TEMPLATE = "template";

        private Fields() {
        }
    }
}
