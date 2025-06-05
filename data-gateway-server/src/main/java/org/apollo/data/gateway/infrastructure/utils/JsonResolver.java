package org.apollo.data.gateway.infrastructure.utils;

import com.fasterxml.jackson.databind.JsonNode;
import org.phoenix.core.json.impl.jackson.JacksonImpl;

/**
 * description: json解析
 *
 * @author zhouxinlei
 * @since 2025-06-05 09:17:47
 */
public class JsonResolver {

    public final static JacksonImpl JACKSON = new JacksonImpl();

    public static void main(String[] args) throws Exception {
        String json = "{\"id\":\"1918130347095379969\",\"userCode\":\"c145c28bb21742d185af7d71ce3666f2\",\"username\":\"13958568288\",\"name\":\"李雪武\",\"gender\":null,\"socialCreditCode\":null,\"phoneNumber\":\"13958568288\",\"status\":true,\"organizationList\":[{\"id\":\"91331102704750918G\",\"type\":\"enterprise\",\"typeName\":\"企业\",\"name\":\"浙江处州建设管理有限公司\"}]}";

        JsonNode rootNode = JACKSON.objectMapper.readTree(json);
        // 获取 organizationList 数组
        JsonNode orgListNode = rootNode.at("/organizationList");

        // 遍历数组
        if (orgListNode.isArray()) {
            for (JsonNode orgNode : orgListNode) {
                int id = orgNode.at("/id").asInt();
                String name = orgNode.at("/name").asText();
                System.out.println("ID: " + id + ", Name: " + name);

                // 处理嵌套的 children 集合
                JsonNode childrenNode = orgNode.at("/children");
                if (childrenNode.isArray()) {
                    for (JsonNode childNode : childrenNode) {
                        int childId = childNode.at("/id").asInt();
                        System.out.println("  Child ID: " + childId);
                    }
                }
            }
        }
    }

}
