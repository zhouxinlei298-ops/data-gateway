package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleSkeletonVO;

import java.util.List;

/**
 * <p>
 * 映射规则模板参数规格。
 * </p>
 * @author zhouxinlei
 * @since 2026-06-14 11:08:15
 * @version 1.0
 */
public record ParamSpec(String name,
                        String label,
                        MappingRuleTemplateParamType type,
                        String placeholder,
                        MappingRuleTemplateDefaultStrategy defaultStrategy,
                        List<MappingRuleSkeletonVO.Option> options) {
}
