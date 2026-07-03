package org.apollo.data.gateway.infrastructure.framework.resolver;

import com.github.sparkzxl.core.base.result.R;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRpcInvocation;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;

import java.util.Map;

/**
 * 数据Schema定义解析处理器接口。
 * <p>
 * 定义了请求数据与响应数据的Schema解析规范，负责根据Schema定义将原始数据
 * 映射为符合目标API要求的请求结构体、请求体数据对象，以及将目标API的响应
 * 解析为统一的响应结果对象。不同的实现可对应不同的Schema协议或解析策略。
 *
 * @author zhouxinlei
 * @since 2025-06-12 15:53:16
 */
public interface DataSchemaDefinitionResolver {

    /**
     * 按目标入参规则组装目标请求结构。
     *
     * @param requestStructureSchemaDefinition 目标请求结构Schema定义
     * @param requestDataParam                 请求数据参数实体类
     * @param invocation                       任务RPC调用上下文
     * @return Map<String, Object>
     */
    Map<String, Object> resolveTargetRequestStructure(String requestStructureSchemaDefinition, RequestDataParam requestDataParam, TaskRpcInvocation invocation);

    /**
     * 按目标入参规则组装目标请求结构（带ServerApiDataExchange上下文）。
     * <p>
     * 默认实现委托给不带exchange的重载方法，子类可覆写以利用exchange中的
     * 请求级缓存（如环境变量缓存）来优化性能。
     *
     * @param targetParamRuleSchema 目标入参规则定义JSON字符串
     * @param requestDataParam                 请求数据参数实体类
     * @param invocation                       任务RPC调用上下文
     * @param exchange                         服务端API数据交换上下文，用于请求级缓存；可为null
     * @return 解析后的请求结构Map
     */
    default Map<String, Object> resolveTargetRequestStructure(String targetParamRuleSchema,
                                                              RequestDataParam requestDataParam,
                                                              TaskRpcInvocation invocation,
                                                              ServerApiDataExchange exchange) {
        return resolveTargetRequestStructure(targetParamRuleSchema, requestDataParam, invocation);
    }

    /**
     * 按请求结构解析定义提取真实业务请求数据。
     * <p>
     * 定义为空时使用完整源请求数据；定义不为空时按 {@code requestDataSchemaDefinition}
     * 提取指定业务数据节点。
     *
     * @param requestDataSchemaDefinition 请求结构解析定义
     * @param data                        源请求数据
     * @return 真实业务请求数据
     */
    RequestBodyData resolveRequestData(String requestDataSchemaDefinition, Map<String, Object> data);

    /**
     * 按响应结构解析定义提取真实业务响应数据。
     * <p>
     * 定义为空时使用完整响应业务数据；定义不为空时按 {@code responseDataSchemaDefinition}
     * 提取指定业务数据节点。
     *
     * @param responseDataSchemaDefinition 响应结构解析定义
     * @param data                         响应结果规则解析出的真实业务响应数据
     * @return 真实业务响应数据
     */
    RequestBodyData resolveBusinessResponseData(String responseDataSchemaDefinition, Object data);

    /**
     * 处理JSON Schema定义并将数据放入指定字段
     *
     * @param requestDataDefinition 请求数据定义
     * @param data                  要放入的数据
     * @return Map<String, Object>
     */
    Map<String, Object> handleRequestDataDefinitionResult(String requestDataDefinition, Object data);

    /**
     * 按响应结果规则解析统一响应结果。
     * <p>
     * 该方法负责从目标接口完整响应包中识别成功状态、错误信息与结果数据，
     * 不负责解析结果数据内部结构。
     *
     * @param responseResultRuleSchema 响应结果规则定义
     * @param data                     响应数据
     * @return 统一响应结果
     */
    R<Object> resolveResponseResult(String responseResultRuleSchema, Map<String, Object> data);

    /**
     * 执行器名称
     *
     * @return String
     */
    String named();
}
