package org.apollo.data.gateway.infrastructure.framework.mapping;

import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 多源字段合成规则。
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
}
