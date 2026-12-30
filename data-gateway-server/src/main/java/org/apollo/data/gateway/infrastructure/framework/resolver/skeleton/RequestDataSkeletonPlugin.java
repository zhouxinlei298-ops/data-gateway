package org.apollo.data.gateway.infrastructure.framework.resolver.skeleton;

import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apollo.data.gateway.infrastructure.framework.enums.RequestSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleKindEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleSkeletonTypeEnum;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

import static org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleSkeletonTypeEnum.WHOLE;
import static org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleSkeletonTypeEnum.WRAP_KEY;

/**
 * 请求结构支持按指定字段包装数据，或直接使用整个请求。
 *
 * @author zhouxinlei
 * @since 2026-12-30
 * @see SchemaRuleSkeletonPlugin
 */
@Component
public class RequestDataSkeletonPlugin extends AbstractSchemaRuleSkeletonPlugin {

    private static final String DATA_KEY = "dataKey";
    private static final String ROLE = RequestSchemaRoleEnum.REQUEST_DATA.getCode();

    @Override
    public SchemaRuleKindEnum kind() {
        return SchemaRuleKindEnum.REQUEST_DATA;
    }

    @Override
    public Set<String> roles() {
        return Set.of(ROLE);
    }

    @Override
    public List<SchemaRuleSkeletonVO> skeletons() {
        return List.of(
                skeleton(WRAP_KEY, "业务数据包在一个字段里", "例如把订单内容放在 dataInfo 字段里。",
                        fieldName(DATA_KEY, "业务数据放在请求的哪个字段", true, "dataInfo", null,
                                "dataInfo", "dataList", "data", "body"),
                        dataType(), toggle(REQUIRED, "调用方必须传吗", true)),
                skeleton(WHOLE, "整个请求就是业务数据", "直接使用整个请求，无需指定字段。", dataType()));
    }

    @Override
    public Rule render(SchemaRuleSkeletonTypeEnum type, ObjectNode config) {
        var format = SchemaFieldTypeEnum.fromCode(config.path(DATA_TYPE).asText());
        String shape = format.isJsonArray() ? "对象数组" : "单个对象";
        if (type == WHOLE) {
            String description = format.isJsonArray() ? "JSON对象集合结构" : "JSON对象请求结构";
            return new Rule(node(format, false).put("description", description).put(ROLE_KEY, ROLE),
                    "将整个请求作为业务数据，格式为" + shape + "。");
        }
        String name = config.path(DATA_KEY).asText();
        boolean required = config.path(REQUIRED).booleanValue();
        var root = node(SchemaFieldTypeEnum.OBJECT, false).put("description", "请求" + name + "结构");
        root.putObject(PROPERTIES).set(name, node(format, required).put("description", name).put(ROLE_KEY, ROLE));
        return new Rule(root, "业务数据放在请求的 " + name + " 字段，格式为" + shape
                + (required ? "，该字段必填。" : "，该字段可选。"));
    }
}
