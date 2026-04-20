package org.apollo.data.gateway.infrastructure.framework.resolver;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.data.gateway.infrastructure.framework.entity.DataFieldMapping;
import org.apollo.data.gateway.infrastructure.framework.utils.Sm4Util;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * JSON数据解析测试
 *
 * @author zhouxinlei
 * @since 2025-06-05 09:17:47
 */
public class DataMappingRequestResolverTest {

    public static void main(String[] args) {
        try {
            // 示例JSON数据
            String jsonStr = "[{\"id\":\"1918130347095379969\",\"userCode\":\"c145c28bb21742d185af7d71ce3666f2\",\"username\":\"13958568288\",\"name\":\"李雪武\",\"gender\":\"男\",\"socialCreditCode\":null,\"phoneNumber\":\"15267018909\",\"status\":true,\"organizationList\":[{\"id\":\"91331102704750918G\",\"type\":\"enterprise\",\"typeName\":\"企业\",\"name\":\"浙江处州建设管理有限公司\"}]}]";

            System.out.println(jsonStr);
            String base64String = Sm4Util.encryptToBase64String("SM4/CTR/PKCS5PADDING", "mbnfq0dwgzltcilw".getBytes(), "viti1sy1pza7zv2d".getBytes(), jsonStr.getBytes());
            System.out.println(base64String);

            // 创建RequestFieldMapping对象列表（使用新格式的param_code）
            List<DataFieldMapping> requestFields = createExampleRequestFields();

            // 解析JSON并生成映射对象
            List<Map<String, Object>> resultMap = DataMappingRequestResolver.parseJsonToList(jsonStr, requestFields);

            // 打印结果
            System.out.println("解析结果:");
            ObjectMapper mapper = new ObjectMapper();
            System.out.println(mapper.writerWithDefaultPrettyPrinter().writeValueAsString(resultMap));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * 创建示例RequestFieldMapping对象列表（使用新格式的param_code）
     *
     * @return List<RequestFieldMapping>
     */
    private static List<DataFieldMapping> createExampleRequestFields() {
        List<DataFieldMapping> fields = new ArrayList<>();

        // 创建基本字段
        addField(fields, "user_id", "/id", "STRING", null);
        addField(fields, "user_code", "/userCode", "STRING", null);
        addField(fields, "user_name", "/username", "STRING", null);
        addField(fields, "real_name", "/name", "STRING", null);
        addField(fields, "gender", "/gender", "STRING", null);
        addField(fields, "phone_number", "/phoneNumber", "STRING", "15267012790");
        addField(fields, "account_status", "/status", "BOOLEAN", null);

        // 创建组织列表字段（新格式）
        addField(fields, "organizationList", "/organizationList", "ARRAY", null);
        addField(fields, "organizationList.id", "/organizationList/id", "ARRAY_STRING", null);
        addField(fields, "organizationList.type", "/organizationList/type", "ARRAY_STRING", null);
        addField(fields, "organizationList.typeName", "/organizationList/typeName", "ARRAY_STRING", null);
        addField(fields, "organizationList.name", "/organizationList/name", "ARRAY_STRING", null);

        // 创建组织列表字段（新格式）
        addField(fields, "organizations", "/organizationList", "ARRAY", null);
        addField(fields, "organizations.id", "/organizationList/id", "ARRAY_STRING", null);
        addField(fields, "organizations.type", "/organizationList/type", "ARRAY_STRING", null);
        addField(fields, "organizations.typeName", "/organizationList/typeName", "ARRAY_STRING", null);
        addField(fields, "organizations.name", "/organizationList/name", "ARRAY_STRING", null);
        return fields;
    }

    /**
     * 创建并添加RequestFieldMapping到列表
     */
    private static void addField(List<DataFieldMapping> fields,
                                 String paramCode,
                                 String paramPath,
                                 String paramType,
                                 String defaultValue) {
        DataFieldMapping field = new DataFieldMapping();
        field.setParamCode(paramCode);
        field.setParamPath(paramPath);
        field.setParamType(paramType);
        field.setDefaultValue(defaultValue);
        field.setRequired(false);
        fields.add(field);
    }
}
