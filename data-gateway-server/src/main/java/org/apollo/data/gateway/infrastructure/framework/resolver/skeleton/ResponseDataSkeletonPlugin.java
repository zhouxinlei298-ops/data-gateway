package org.apollo.data.gateway.infrastructure.framework.resolver.skeleton;

import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apollo.data.gateway.infrastructure.framework.enums.ResponseDataSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleKindEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleSkeletonTypeEnum;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

import static org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleSkeletonTypeEnum.EXTRACT_FIELD;
import static org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleSkeletonTypeEnum.WHOLE;

/**
 * 响应结构支持直接使用整个响应，或从指定字段提取数据。
 *
 * @author zhouxinlei
 * @since 2026-12-30
 * @see SchemaRuleSkeletonPlugin
 */
@Component
public class ResponseDataSkeletonPlugin extends AbstractSchemaRuleSkeletonPlugin {

    private static final String DATA_FIELD = "dataField";
    private static final String ROLE = ResponseDataSchemaRoleEnum.RESPONSE_DATA.getCode();

    @Override
    public SchemaRuleKindEnum kind() {
        return SchemaRuleKindEnum.RESPONSE_DATA;
    }

    @Override
    public Set<String> roles() {
        return Set.of(ROLE);
    }

    @Override
    public List<SchemaRuleSkeletonVO> skeletons() {
        return List.of(
                skeleton(WHOLE, "整个响应就是业务数据",
                        "直接使用整个响应，无需指定字段。配置后响应会先解密，再按任务的重新加密开关处理；不配置时加密响应原样返回。",
                        dataType()),
                skeleton(EXTRACT_FIELD, "从某个字段里取业务数据",
                        "例如只取响应中 data 字段的内容。配置后响应会先解密，再按任务的重新加密开关处理；不配置时加密响应原样返回。",
                        fieldName(DATA_FIELD, "业务数据放在响应的哪个字段", true, "data", null,
                                "data", "result", "body", "dataList"),
                        dataType(), toggle(REQUIRED, "这个字段必须存在吗", false)));
    }

    @Override
    public Rule render(SchemaRuleSkeletonTypeEnum type, ObjectNode config) {
        var format = SchemaFieldTypeEnum.fromCode(config.path(DATA_TYPE).asText());
        String shape = format.isJsonArray() ? "对象数组" : "单个对象";
        if (type == WHOLE) {
            String description = format.isJsonArray() ? "JSON对象集合响应结构" : "JSON对象响应结构";
            return new Rule(node(format, false).put("description", description).put(ROLE_KEY, ROLE),
                    "将整个响应作为业务数据，格式为" + shape + "。");
        }
        String name = config.path(DATA_FIELD).asText();
        boolean required = config.path(REQUIRED).booleanValue();
        var root = node(SchemaFieldTypeEnum.OBJECT, false).put("description", "响应" + name + "结构");
        root.putObject(PROPERTIES).set(name, node(format, required).put("description", name).put(ROLE_KEY, ROLE));
        return new Rule(root, "从响应中提取 " + name + " 字段，格式为" + shape
                + (required ? "，该字段必填。" : "，该字段可选。"));
    }
}
