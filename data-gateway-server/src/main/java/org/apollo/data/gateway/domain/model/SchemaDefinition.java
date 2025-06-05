package org.apollo.data.gateway.domain.model;

import cn.hutool.core.util.IdUtil;
import cn.hutool.json.JSONUtil;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apollo.data.gateway.domain.constant.enums.FieldTypeEnum;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * description:
 *
 * @author zhouxinlei
 * @since 2025-06-04 16:45:07
 */
@NoArgsConstructor
@Data
public class SchemaDefinition implements Serializable {

    private static final long serialVersionUID = 7116749412529123836L;
    /**
     * 字段类型
     */
    private FieldTypeEnum type;

    /**
     * 字段描述
     */
    private String description;

    /**
     * 是否必填
     */
    private List<String> required;

    private Map<String, SchemaDefinition> properties;


    public static void main(String[] args) {
        SchemaDefinition schemaDefinition = new SchemaDefinition();
        schemaDefinition.setType(FieldTypeEnum.OBJECT);
        schemaDefinition.setDescription("请求参数");
        Map<String, SchemaDefinition> properties = new HashMap<>();
        SchemaDefinition dataInfoDefinition = new SchemaDefinition();
        dataInfoDefinition.setType(FieldTypeEnum.OBJECT);
        dataInfoDefinition.setDescription("dataInfo");
        properties.put("dataInfo", dataInfoDefinition);
        schemaDefinition.setProperties(properties);
        List<String> arrayList = new ArrayList<>();
        arrayList.add("dataInfo");
        schemaDefinition.setRequired(arrayList);
        System.out.println(JSONUtil.toJsonStr(schemaDefinition));
        System.out.println(IdUtil.getSnowflakeNextId());
    }

}
