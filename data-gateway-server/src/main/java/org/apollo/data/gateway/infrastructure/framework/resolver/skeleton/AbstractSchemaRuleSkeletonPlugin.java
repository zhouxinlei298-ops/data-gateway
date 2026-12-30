package org.apollo.data.gateway.infrastructure.framework.resolver.skeleton;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleSkeletonTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.skeleton.SchemaRuleSkeletonVO.Field;
import org.apollo.data.gateway.infrastructure.framework.resolver.skeleton.SchemaRuleSkeletonVO.Option;

import java.util.List;

/**
 * 统一组装配置项和结构节点，避免各插件对同一槽位给出不同约束。
 *
 * @author zhouxinlei
 * @since 2026-12-30
 * @see SchemaRuleSkeletonPlugin
 */
public abstract class AbstractSchemaRuleSkeletonPlugin implements SchemaRuleSkeletonPlugin {

    protected static final String FIELD_PATTERN = "^[A-Za-z0-9_.\\-]{1,64}$";
    protected static final String DATA_TYPE = "dataType";
    protected static final String TYPE = "type";
    protected static final String REQUIRED = "required";
    protected static final String ROLE_KEY = "x-role";
    protected static final String PROPERTIES = "properties";

    protected SchemaRuleSkeletonVO skeleton(SchemaRuleSkeletonTypeEnum type, String label, String description,
                                            Field... fields) {
        return new SchemaRuleSkeletonVO(kind(), type, label, description, List.of(fields));
    }

    protected Field fieldName(String name, String label, boolean required, String initial, String help,
                              String... suggestions) {
        return new Field(name, label, required, "autocomplete", List.of(), initial, List.of(suggestions),
                FIELD_PATTERN, help, List.of(), List.of());
    }

    protected Field toggle(String name, String label, boolean initial) {
        return new Field(name, label, true, "switch", List.of(), initial, List.of(), null, null, List.of(), List.of());
    }

    protected Field select(String name, String label, String initial, List<Option> options) {
        return new Field(name, label, true, "select", options, initial, List.of(), null, null, List.of(), List.of());
    }

    protected Field dataType() {
        return select(DATA_TYPE, "业务数据格式", SchemaFieldTypeEnum.JSON.getCode(), List.of(
                new Option("单个对象", SchemaFieldTypeEnum.JSON.getCode()),
                new Option("对象数组", SchemaFieldTypeEnum.JSON_ARRAY.getCode())));
    }

    protected ObjectNode node(SchemaFieldTypeEnum type, boolean required) {
        return JsonNodeFactory.instance.objectNode().put(TYPE, type.getCode()).put(REQUIRED, required);
    }
}
