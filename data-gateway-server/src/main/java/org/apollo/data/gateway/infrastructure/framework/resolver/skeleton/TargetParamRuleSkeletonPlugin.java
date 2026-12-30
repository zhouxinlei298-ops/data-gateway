package org.apollo.data.gateway.infrastructure.framework.resolver.skeleton;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apollo.data.gateway.infrastructure.framework.enums.RequestSchemaDatasourceEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleKindEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleSkeletonTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.skeleton.SchemaRuleSkeletonVO.Field;
import org.apollo.data.gateway.infrastructure.framework.resolver.skeleton.SchemaRuleSkeletonVO.Option;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleSkeletonTypeEnum.ENVELOPE_FORWARD;

/**
 * 按字段清单组装目标请求，保留对象层级和来源。
 *
 * @author zhouxinlei
 * @since 2026-12-30
 * @see SchemaRuleSkeletonPlugin
 */
@Component
public class TargetParamRuleSkeletonPlugin extends AbstractSchemaRuleSkeletonPlugin {

    private static final String FIELDS = "fields";
    private static final String NAME = "name";
    private static final String SOURCE = "source";
    private static final String CHILDREN = "children";
    private static final String REQUEST_PARAM = RequestSchemaDatasourceEnum.REQUEST_PARAM.getCode();
    private static final String TRANSFORM_TASK = RequestSchemaDatasourceEnum.TRANSFORM_TASK.getCode();
    private static final String ENVIRONMENT = RequestSchemaDatasourceEnum.ENVIRONMENT_VARIABLE.getCode();
    private static final List<Option> SOURCES = List.of(
            new Option("调用方请求参数", REQUEST_PARAM), new Option("目标应用环境变量", ENVIRONMENT),
            new Option("映射后的业务数据", TRANSFORM_TASK));

    @Override
    public SchemaRuleKindEnum kind() {
        return SchemaRuleKindEnum.TARGET_PARAM_RULE;
    }

    @Override
    public Set<String> roles() {
        return Set.of(REQUEST_PARAM, TRANSFORM_TASK, ENVIRONMENT);
    }

    @Override
    public List<SchemaRuleSkeletonVO> skeletons() {
        var formats = Arrays.stream(SchemaFieldTypeEnum.values())
                .map(type -> new Option(type.getMessage(), type.getCode())).toList();
        var columns = List.of(
                fieldName(NAME, "字段名", true, "", null, "param", "body", "cstNo", "version", "platNo", "signType"),
                select(TYPE, "格式", SchemaFieldTypeEnum.STRING.getCode(), formats),
                select(SOURCE, "值从哪里来", REQUEST_PARAM, SOURCES),
                toggle(REQUIRED, "必填", false));
        var initial = List.of(
                Map.of(NAME, "code", TYPE, SchemaFieldTypeEnum.STRING.getCode(), SOURCE, REQUEST_PARAM, REQUIRED, true),
                Map.of(NAME, "param", TYPE, SchemaFieldTypeEnum.STRING.getCode(), SOURCE, TRANSFORM_TASK, REQUIRED, false));
        var fields = new Field(FIELDS, "发给目标的请求体有哪些字段", true, "field-table", List.of(), initial,
                List.of(), null, "映射后的业务数据只能放一处，对象可以添加一层子字段。", columns,
                SchemaRuleValidator.requestParamNames());
        return List.of(skeleton(ENVELOPE_FORWARD, "固定格式加业务数据",
                "把映射后的业务数据和调用方请求参数、目标应用环境变量一起发给目标。", fields));
    }

    @Override
    public Rule render(SchemaRuleSkeletonTypeEnum type, ObjectNode config) {
        var root = node(SchemaFieldTypeEnum.OBJECT, true).put("description", "目标入参请求结构");
        List<String> summary = new ArrayList<>();
        appendFields(root.putObject(PROPERTIES), config.path(FIELDS), "", summary);
        return new Rule(root, String.join("，", summary) + "。");
    }

    private void appendFields(ObjectNode properties, JsonNode fields, String prefix, List<String> summary) {
        for (JsonNode field : fields) {
            String name = field.path(NAME).asText();
            var type = SchemaFieldTypeEnum.fromCode(field.path(TYPE).asText());
            var child = node(type, field.path(REQUIRED).booleanValue());
            properties.set(name, child);
            if (type.isObject()) {
                appendFields(child.putObject(PROPERTIES), field.path(CHILDREN), prefix + name + ".", summary);
            } else {
                String source = field.path(SOURCE).asText();
                child.put("datasource", source);
                String label = SOURCES.stream().filter(item -> item.value().equals(source))
                        .findFirst().orElseThrow().label();
                summary.add(prefix + name + " 取自" + label);
            }
        }
    }
}
