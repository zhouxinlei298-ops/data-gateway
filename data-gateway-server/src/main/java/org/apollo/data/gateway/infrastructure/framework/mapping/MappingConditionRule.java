package org.apollo.data.gateway.infrastructure.framework.mapping;

import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;

import java.io.Serial;
import java.io.Serializable;

/**
 * 字段条件映射规则。
 */
@Getter
@Builder
@Jacksonized
public class MappingConditionRule implements Serializable {

    @Serial
    private static final long serialVersionUID = -3591532389578238964L;

    private final String leftPath;
    private final MappingConditionOperator operator;
    private final String rightValue;
}
