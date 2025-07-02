package org.apollo.data.gateway.infrastructure.framework.resolver;

import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRequestData;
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
     * @param data                        请求数据
     * @return RequestBodyData
     */
    RequestBodyData resolver2RequestData(String requestDataSchemaDefinition, Map<String, Object> data);

    /**
     * 解析请求Body数据至请求结构
     *
     * @param requestStructureSchemaDefinition 请求结构Schema定义
     * @param requestDataParam                 请求数据参数实体类
     * @param targetRequestData                任务请求数据
     * @return Map<String, Object>
     */
    Map<String, Object> resolver2RequestStructureData(String requestStructureSchemaDefinition, RequestDataParam requestDataParam, TaskRequestData targetRequestData);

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
