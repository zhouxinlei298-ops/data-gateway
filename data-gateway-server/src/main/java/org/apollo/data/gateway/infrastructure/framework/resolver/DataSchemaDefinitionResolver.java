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
 * 映射为符合目标API要求的目标请求数据、请求体数据对象，以及将目标API的响应
 * 解析为统一的响应结果对象。不同的实现可对应不同的Schema协议或解析策略。
 *
 * @author zhouxinlei
 * @since 2025-06-12 15:53:16
 */
public interface DataSchemaDefinitionResolver {

    /**
     * 按任务侧目标入参规则解析目标请求数据。
     * <p>
     * {@code targetParamRuleSchema} 是转换任务保存的目标请求数据定义，
     * 解析结果用于作为调用目标 API 的实际请求参数。
     *
     * @param targetParamRuleSchema 任务侧目标入参规则定义JSON字符串
     * @param requestDataParam      请求数据参数实体类
     * @param invocation            任务RPC调用上下文
     * @return 目标API请求数据
     */
    Map<String, Object> resolveTargetRequestData(String targetParamRuleSchema, RequestDataParam requestDataParam, TaskRpcInvocation invocation);

    /**
     * 按任务侧目标入参规则解析目标请求数据（带ServerApiDataExchange上下文）。
     * <p>
     * 默认实现委托给不带exchange的重载方法，子类可覆写以利用exchange中的
     * 请求级缓存（如环境变量缓存）来优化性能。
     *
     * @param targetParamRuleSchema 任务侧目标入参规则定义JSON字符串
     * @param requestDataParam      请求数据参数实体类
     * @param invocation            任务RPC调用上下文
     * @param exchange              服务端API数据交换上下文，用于请求级缓存；可为null
     * @return 目标API请求数据
     */
    default Map<String, Object> resolveTargetRequestData(String targetParamRuleSchema,
                                                         RequestDataParam requestDataParam,
                                                         TaskRpcInvocation invocation,
                                                         ServerApiDataExchange exchange) {
        return resolveTargetRequestData(targetParamRuleSchema, requestDataParam, invocation);
    }

    /**
     * 按请求结构解析定义提取源API真实业务请求数据。
     * <p>
     * 定义为空时使用完整源请求数据；定义不为空时按 {@code requestDataSchema}
     * 提取 {@code x-role=request_data} 标记的业务数据节点。
     *
     * @param requestDataSchema 请求结构解析定义
     * @param data              源请求数据
     * @return 真实业务请求数据
     */
    RequestBodyData resolveSourceRequestData(String requestDataSchema, Map<String, Object> data);

    /**
     * 按目标API请求结构定义包装映射后的业务请求数据。
     * <p>
     * 定义为空时直接返回映射后的业务数据；定义不为空时，将业务数据放入
     * {@code x-role=request_data} 标记的目标请求结构节点中。
     *
     * @param targetRequestDataSchema 目标API请求结构解析定义
     * @param data              字段映射后的目标业务请求数据
     * @return 目标API完整请求体数据
     */
    RequestBodyData resolveTargetRequestBody(String targetRequestDataSchema, Object data);

    /**
     * 按响应结构解析定义提取真实业务响应数据。
     * <p>
     * 定义为空时使用完整响应业务数据；定义不为空时按 {@code responseDataSchema}
     * 提取 {@code x-role=response_data} 标记的业务数据节点。
     *
     * @param responseDataSchema 响应结构解析定义
     * @param data               响应模型解析得到的真实业务响应数据
     * @return 真实业务响应数据
     */
    RequestBodyData resolveResponseData(String responseDataSchema, Object data);

    /**
     * 按响应模型解析定义解析统一响应结果。
     * <p>
     * 该方法负责从目标接口完整响应包中识别成功状态、错误信息与结果数据，
     * 不负责解析结果数据内部结构。
     *
     * @param responseResultSchema 响应模型解析定义
     * @param data                 响应数据
     * @return 统一响应结果
     */
    R<Object> resolveResponseModel(String responseResultSchema, Map<String, Object> data);

    /**
     * 执行器名称
     *
     * @return String
     */
    String named();
}
