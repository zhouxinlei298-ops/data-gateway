package org.apollo.data.gateway.infrastructure.framework.resolver.skeleton;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import com.fasterxml.jackson.databind.introspect.BeanPropertyDefinition;
import com.github.sparkzxl.core.support.ArgumentException;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.enums.RequestSchemaDatasourceEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.RequestSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.ResponseDataSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.ResponseSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleKindEnum;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

import static org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver.OBJECT_MAPPER;

/**
 * 模板保存和导入时，按运行时解析器的取值范围校验结构规则。
 *
 * @author zhouxinlei
 * @since 2026-12-30
 * @see org.apollo.data.gateway.infrastructure.framework.resolver.GeneralDataSchemaDefinitionResolver
 */
@Component
public class SchemaRuleValidator {

    private static final String ROLE = "x-role";
    private static final String PROPERTIES = "properties";
    private static final String DATASOURCE = "datasource";

    private static final ObjectReader DEFINITION_READER = new ObjectMapper().reader()
            .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS, DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY);
    private static final List<String> REQUEST_PARAM_NAMES = OBJECT_MAPPER.getSerializationConfig()
            .introspect(OBJECT_MAPPER.constructType(RequestDataParam.class)).findProperties().stream()
            .filter(BeanPropertyDefinition::couldSerialize)
            .map(BeanPropertyDefinition::getName)
            .toList();

    /**
     * 返回与运行时转换请求参数为 Map 时一致的字段候选。
     *
     * @return 入站协议可取值的字段名
     */
    public static List<String> requestParamNames() {
        return REQUEST_PARAM_NAMES;
    }

    /**
     * 校验模板生成的定义或导入文件中的结构规则。
     *
     * @param kind 结构规则种类
     * @param definition 结构规则 JSON
     * @throws ArgumentException 规则结构不符合对应种类的解析要求
     */
    public void validate(SchemaRuleKindEnum kind, String definition) {
        ArgumentAssert.notNull(kind, "请选择结构规则种类");
        ArgumentAssert.notEmpty(definition, "结构规则不能为空");
        JsonNode root;
        try {
            root = DEFINITION_READER.readTree(definition);
        } catch (JsonProcessingException ex) {
            throw new ArgumentException("结构规则格式不正确，请检查是否为合法的 JSON 对象");
        }
        ArgumentAssert.isTrue(root != null && root.isObject(), "结构规则必须是 JSON 对象");
        validateNode(kind, root);
        switch (kind) {
            case REQUEST_DATA -> validateDataRole(root, RequestSchemaRoleEnum.REQUEST_DATA.getCode());
            case RESPONSE_DATA -> validateDataRole(root, ResponseDataSchemaRoleEnum.RESPONSE_DATA.getCode());
            case RESPONSE_RESULT -> validateResponseResult(root);
            case TARGET_PARAM_RULE -> ArgumentAssert.isTrue(countMappedLeaves(root) == 1,
                    "目标入参中必须且只能有一个字段接收映射后的业务数据");
        }
    }

    private void validateNode(SchemaRuleKindEnum kind, JsonNode node) {
        ArgumentAssert.isTrue(node.isObject(), "结构规则的每个字段必须是 JSON 对象");
        SchemaFieldTypeEnum type = SchemaFieldTypeEnum.fromCode(node.path("type").textValue());
        ArgumentAssert.notNull(type, "字段类型缺失或不支持，请使用大写类型名称");
        if (node.hasNonNull(ROLE)) {
            ArgumentAssert.isTrue(supportsRole(kind, node.get(ROLE).textValue()), "字段用途与结构规则种类不匹配");
        }
        if (node.hasNonNull(DATASOURCE)) {
            ArgumentAssert.notNull(RequestSchemaDatasourceEnum.get(node.get(DATASOURCE).textValue()), "字段取值来源无效");
        }
        if (node.hasNonNull(PROPERTIES)) {
            JsonNode properties = node.get(PROPERTIES);
            ArgumentAssert.isTrue(properties.isObject(), "子字段定义必须是 JSON 对象");
            if (kind == SchemaRuleKindEnum.TARGET_PARAM_RULE) {
                ArgumentAssert.isTrue(type.isObject(), "目标入参只有对象类型可以包含子字段");
            }
            properties.forEach(child -> validateNode(kind, child));
        }
    }

    private boolean supportsRole(SchemaRuleKindEnum kind, String role) {
        return switch (kind) {
            case REQUEST_DATA -> Arrays.stream(RequestSchemaRoleEnum.values()).anyMatch(r -> r.getCode().equals(role));
            case RESPONSE_DATA -> ResponseDataSchemaRoleEnum.RESPONSE_DATA.getCode().equals(role);
            case RESPONSE_RESULT -> ResponseSchemaRoleEnum.get(role) != null;
            case TARGET_PARAM_RULE -> false;
        };
    }

    private void validateDataRole(JsonNode root, String role) {
        // 运行时只从根或一级字段取业务数据，更深的标记不能代替它们。
        int count = role.equals(root.path(ROLE).textValue()) ? 1 : 0;
        for (JsonNode property : root.path(PROPERTIES)) {
            if (role.equals(property.path(ROLE).textValue())) {
                count++;
            }
        }
        ArgumentAssert.isTrue(count == 1, "请在整体或一级字段中指定且仅指定一处业务数据");
    }

    private void validateResponseResult(JsonNode root) {
        boolean decidable = false;
        for (JsonNode property : root.path(PROPERTIES)) {
            ResponseSchemaRoleEnum role = ResponseSchemaRoleEnum.get(property.path(ROLE).textValue());
            ArgumentAssert.notNull(role, "响应模型的每个一级字段都必须指定用途");
            String matchValue = property.path("matchValue").textValue();
            if (role == ResponseSchemaRoleEnum.STATUS_CODE
                    || (role == ResponseSchemaRoleEnum.ERROR_CODE && matchValue != null && !matchValue.isBlank())) {
                decidable = true;
            }
        }
        ArgumentAssert.isTrue(decidable, "响应模型必须指定状态码，或为错误码设置非空的成功匹配值");
    }

    private int countMappedLeaves(JsonNode object) {
        int count = 0;
        for (var field : object.path(PROPERTIES).properties()) {
            JsonNode child = field.getValue();
            if (SchemaFieldTypeEnum.OBJECT.getCode().equals(child.path("type").textValue())) {
                count += countMappedLeaves(child);
                continue;
            }
            RequestSchemaDatasourceEnum source = RequestSchemaDatasourceEnum.get(child.path(DATASOURCE).textValue());
            if (child.path("required").asBoolean()) {
                ArgumentAssert.notNull(source, "目标入参的必填字段必须指定取值来源");
            }
            if (source == RequestSchemaDatasourceEnum.REQUEST_PARAM) {
                ArgumentAssert.isTrue(REQUEST_PARAM_NAMES.contains(field.getKey()), "请从调用方请求参数中选择已有字段");
            }
            if (source == RequestSchemaDatasourceEnum.TRANSFORM_TASK) {
                count++;
            }
        }
        return count;
    }
}
