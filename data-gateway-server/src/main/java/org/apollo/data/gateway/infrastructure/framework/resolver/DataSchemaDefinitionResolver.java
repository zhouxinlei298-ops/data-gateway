package org.apollo.data.gateway.infrastructure.framework.resolver;

import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.phoenix.core.base.result.R;

import java.util.Map;

/**
 * description: 数据Schema定义解析处理器
 *
 * @author zhouxinlei
 * @since 2025-06-12 15:53:16
 */
public interface DataSchemaDefinitionResolver {

    /**
     * 解析请求参数至请求Body数据
     *
     * @param requestDataSchemaDefinition Schema定义
     * @param data             请求数据
     * @return RequestBodyData
     */
    RequestBodyData resolver2RequestData(String requestDataSchemaDefinition, Map<String, Object> data);

    /**
     * 处理JSON Schema定义并将数据放入指定字段
     *
     * @param schemaDefinition Schema定义
     * @param data             要放入的数据
     * @return Map<String, Object>
     */
    Map<String, Object> processJsonData(String schemaDefinition, Object data);

    /**
     * 解析响应体至响应数据对象
     *
     * @param schemaDefinition Schema定义
     * @param data             请求数据
     * @return RequestBodyData
     */
    R<Object> responseToResult(String schemaDefinition, Map<String, Object> data);

    /**
     * 执行器名称
     *
     * @return String
     */
    String named();
}
