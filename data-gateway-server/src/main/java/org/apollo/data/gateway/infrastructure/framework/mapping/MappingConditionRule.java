package org.apollo.data.gateway.infrastructure.framework.mapping;

import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;

import java.io.Serial;
import java.io.Serializable;

/**
 * <p>
 * 字段条件映射规则。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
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

    public static final class Fields {

        public static final String LEFT_PATH = "leftPath";
        public static final String OPERATOR = "operator";
        public static final String RIGHT_VALUE = "rightValue";

        private Fields() {
        }
    }
}
