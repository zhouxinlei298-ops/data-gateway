package org.apollo.data.gateway.infrastructure.framework.resolver.skeleton;

import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleKindEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleSkeletonTypeEnum;

import java.util.List;
import java.util.Set;

/** 每个种类由一个插件统一声明模板、运行时角色和渲染规则。 */
public interface SchemaRuleSkeletonPlugin {

    SchemaRuleKindEnum kind();

    List<SchemaRuleSkeletonVO> skeletons();

    /** 目标入参按数据来源分派，其余种类按字段角色分派。 */
    Set<String> roles();

    Rule render(SchemaRuleSkeletonTypeEnum type, ObjectNode config);

    record Rule(ObjectNode definition, String summary) {
    }
}
