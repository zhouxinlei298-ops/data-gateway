package org.apollo.data.gateway.infrastructure.framework.resolver.skeleton;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apollo.data.gateway.infrastructure.framework.enums.ResponseSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleKindEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleSkeletonTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.skeleton.SchemaRuleSkeletonVO.Field;
import org.apollo.data.gateway.infrastructure.framework.resolver.skeleton.SchemaRuleSkeletonVO.Option;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleSkeletonTypeEnum.MATCH_VALUE;
import static org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleSkeletonTypeEnum.STATUS_CODE;

/**
 * 用状态码或约定值判定成败，保留结果与错误消息的兜底顺序。
 *
 * @author zhouxinlei
 * @since 2026-12-30
 * @see SchemaRuleSkeletonPlugin
 */
@Component
public class ResponseResultSkeletonPlugin extends AbstractSchemaRuleSkeletonPlugin {

    private static final String STATUS_CODE_FIELD = "statusCodeField";
    private static final String STATUS_CODE_TYPE = "statusCodeType";
    private static final String STATUS_MESSAGE_FIELD = "statusMessageField";
    private static final String STATUS_MESSAGE_REQUIRED = "statusMessageRequired";
    private static final String RESULT_DATA_FIELDS = "resultDataFields";
    private static final String ERROR_CODE_FIELD = "errorCodeField";
    private static final String ERROR_MESSAGE_FIELDS = "errorMessageFields";
    private static final String MATCH_FIELD = "matchField";
    private static final String MATCH_TYPE = "matchType";
    private static final String MATCH_VALUE_KEY = "matchValue";
    private static final String STATUS_HELP = "等于 200 算成功。对方用 0 表示成功时，请选「看某个字段等于约定值」。";
    private static final List<Option> FORMATS = List.of(
            new Option("数字", SchemaFieldTypeEnum.NUMBER.getCode()),
            new Option("字符串", SchemaFieldTypeEnum.STRING.getCode()));

    @Override
    public SchemaRuleKindEnum kind() {
        return SchemaRuleKindEnum.RESPONSE_RESULT;
    }

    @Override
    public Set<String> roles() {
        return Set.of(ResponseSchemaRoleEnum.STATUS_CODE.getCode(), ResponseSchemaRoleEnum.STATUS_MESSAGE.getCode(),
                ResponseSchemaRoleEnum.RESULT_DATA.getCode(), ResponseSchemaRoleEnum.ERROR_CODE.getCode(),
                ResponseSchemaRoleEnum.ERROR_MESSAGE.getCode());
    }

    @Override
    public List<SchemaRuleSkeletonVO> skeletons() {
        return List.of(
                skeleton(STATUS_CODE, "看状态码", "靠一个状态码字段判断成功，" + STATUS_HELP,
                        fieldName(STATUS_CODE_FIELD, "哪个字段表示状态码", true, "code", STATUS_HELP,
                                "code", "status", "statusCode", "ret"),
                        select(STATUS_CODE_TYPE, "格式", SchemaFieldTypeEnum.NUMBER.getCode(), FORMATS),
                        fieldName(STATUS_MESSAGE_FIELD, "哪个字段是提示消息", false, "message", null,
                                "message", "msg", "statusMessage"),
                        toggle(STATUS_MESSAGE_REQUIRED, "提示消息必须存在", false),
                        tags(RESULT_DATA_FIELDS, "哪些字段放返回结果", "result", "data", "body"),
                        fieldName(ERROR_CODE_FIELD, "哪个字段是错误码", false, "errorCode", null, "errorCode", "errCode"),
                        tags(ERROR_MESSAGE_FIELDS, "哪些字段是错误信息", "errorMessage", "errorMsg", "msg")),
                skeleton(MATCH_VALUE, "看某个字段等于约定值", "例如 respCode 等于 00000000 时算成功。",
                        fieldName(MATCH_FIELD, "哪个字段判断成功", true, "respCode", null, "respCode", "code", "status"),
                        select(MATCH_TYPE, "格式", SchemaFieldTypeEnum.STRING.getCode(), FORMATS),
                        new Field(MATCH_VALUE_KEY, "等于什么值算成功", true, "input", List.of(), "00000000",
                                List.of(), null, "按原值匹配，保留开头的零。", List.of(), List.of()),
                        tags(RESULT_DATA_FIELDS, "哪些字段放返回结果", "body", "data", "result"),
                        tags(ERROR_MESSAGE_FIELDS, "哪些字段是错误信息", "respMsg", "errorMessage", "msg")));
    }

    private Field tags(String key, String label, String... names) {
        return new Field(key, label, false, "tags", List.of(), List.of(names[0]), List.of(names), FIELD_PATTERN,
                "按输入顺序取第一个有值的字段。", List.of(), List.of());
    }

    @Override
    public Rule render(SchemaRuleSkeletonTypeEnum type, ObjectNode config) {
        // 存量国泰新点定义的根节点标为非必填，运行时只读取属性的必填标记。
        var root = node(SchemaFieldTypeEnum.OBJECT, config.path("rootRequired").asBoolean(true))
                .put("description", "响应信息模型");
        var properties = root.putObject(PROPERTIES);
        String summary;
        if (type == STATUS_CODE) {
            String code = config.path(STATUS_CODE_FIELD).asText();
            put(properties, code, SchemaFieldTypeEnum.fromCode(config.path(STATUS_CODE_TYPE).asText()), true,
                    ResponseSchemaRoleEnum.STATUS_CODE, "响应状态码");
            summary = code + " 等于 200 算成功";
            String message = config.path(STATUS_MESSAGE_FIELD).asText("");
            if (!message.isEmpty()) {
                boolean required = config.path(STATUS_MESSAGE_REQUIRED).booleanValue();
                put(properties, message, SchemaFieldTypeEnum.STRING, required, ResponseSchemaRoleEnum.STATUS_MESSAGE, "响应消息");
                summary += "，提示消息取 " + message + (required ? "（必填）" : "（可选）");
            }
        } else {
            String field = config.path(MATCH_FIELD).asText();
            String value = config.path(MATCH_VALUE_KEY).asText();
            put(properties, field, SchemaFieldTypeEnum.fromCode(config.path(MATCH_TYPE).asText()), true,
                    ResponseSchemaRoleEnum.ERROR_CODE, "错误异常码").put(MATCH_VALUE_KEY, value);
            summary = field + " 等于 " + value + " 算成功";
        }
        summary += candidates(properties, config.path(RESULT_DATA_FIELDS), true);
        String error = config.path(ERROR_CODE_FIELD).asText("");
        if (type == STATUS_CODE && !error.isEmpty()) {
            put(properties, error, SchemaFieldTypeEnum.STRING, false, ResponseSchemaRoleEnum.ERROR_CODE, "错误异常码");
            summary += "，错误码取 " + error;
        }
        summary += candidates(properties, config.path(ERROR_MESSAGE_FIELDS), false);
        return new Rule(root, summary + "。");
    }

    private String candidates(ObjectNode properties, JsonNode fields, boolean result) {
        List<String> names = new ArrayList<>();
        for (JsonNode field : fields) {
            String name = field.asText();
            names.add(name);
            if (result) {
                put(properties, name, SchemaFieldTypeEnum.OBJECT, false, ResponseSchemaRoleEnum.RESULT_DATA, "返回值");
            } else {
                // 保留字典中缩写消息字段的描述，不改变它们的错误信息角色。
                String description = Set.of("msg", "errorMsg").contains(name) ? "响应消息" : "错误信息";
                put(properties, name, SchemaFieldTypeEnum.STRING, false, ResponseSchemaRoleEnum.ERROR_MESSAGE, description);
            }
        }
        return names.isEmpty() ? "" : (result ? "，返回结果" : "，错误信息")
                + (names.size() == 1 ? "取 " : "依次取 ") + String.join("、", names);
    }

    private ObjectNode put(ObjectNode properties, String name, SchemaFieldTypeEnum type, boolean required,
                           ResponseSchemaRoleEnum role, String description) {
        var field = node(type, required).put("description", description).put(ROLE_KEY, role.getCode());
        properties.set(name, field);
        return field;
    }
}
