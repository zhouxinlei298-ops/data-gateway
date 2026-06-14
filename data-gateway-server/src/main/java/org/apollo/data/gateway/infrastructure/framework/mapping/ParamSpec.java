package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleSkeletonVO;

import java.util.List;

/**
 * 映射规则模板参数规格。
 */
public record ParamSpec(String name,
                        String label,
                        MappingRuleTemplateParamType type,
                        String placeholder,
                        MappingRuleTemplateDefaultStrategy defaultStrategy,
                        List<MappingRuleSkeletonVO.Option> options) {
}
