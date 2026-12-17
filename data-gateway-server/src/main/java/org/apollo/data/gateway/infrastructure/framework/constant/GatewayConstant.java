package org.apollo.data.gateway.infrastructure.framework.constant;

/**
 * description: 数据网关核心常量定义类，用于 ApiFilter 链路中的上下文属性键和缓存键
 * <p>
 * 这些常量在 ApiFilterChain 的 Mono 管道中作为属性键使用，
 * 用于在多个 ApiFilter 之间传递和共享运行时数据。
 * 也用于 Redis/Memory 缓存的键命名。
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-11 13:47:07
 */
public class GatewayConstant {

    /**
     * 请求早期配置预取容器的上下文属性键（性能优化 T4 读合并）。
     * <p>
     * 由 {@code IpAccessValidationApiFilter} 填充，后续过滤器消费，
     * 详见 {@link org.apollo.data.gateway.infrastructure.framework.cache.RequestConfigPrefetcher}。
     * </p>
     */
    public static final String GATEWAY_REQUEST_CONFIG_PREFETCH = "gateway_request_config_prefetch";

    /**
     * 源应用 API 数据的上下文属性键。
     * <p>
     * 用于存储经过应用认证后解析出的源 API 定义数据，
     * 包含源 API 的字段结构、请求方式等信息。
     * </p>
     */
    public static final String GATEWAY_SOURCE_APPLICATION_API_DATA = "gateway_source_application_api_data";

    /**
     * 源请求包装结构化的对象上下文属性键。
     * <p>
     * 用于存储当前 ApiFilter 链路中的 {@code RequestBodyData} 包装对象。该包装对象的 body
     * 会在请求映射阶段更新为 schema 处理后的业务请求体。
     * </p>
     */
    public static final String GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY = "gateway_source_request_schema_data_body";

    /**
     * 源请求解密后 Body 的上下文属性键。
     * <p>
     * 用于存储经过解密处理后的完整源请求体数据，
     * 对应 TaskRequest Body Role 中的 ORIGINAL_DECRYPT 角色。
     * </p>
     */
    public static final String GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY = "gateway_source_request_data_decrypt_body";

    /**
     * 当前任务 RPC 请求列表的上下文属性键。
     * <p>
     * 用于存储 {@code TransformTaskInstanceCreateApiFilter} 生成的
     * {@code List<TaskRpcInvocation>}。列表元素包含转换任务元数据、目标应用/API 信息，
     * 以及实际的 {@code TaskRpcRequest}，供后续 RPC 执行统计和响应处理过滤器复用。
     * </p>
     */
    public static final String GATEWAY_CURRENT_TASK_RPC_INVOCATION_LIST = "gateway_current_task_rpc_invocation_list";

    /**
     * 当前转换任务实例列表的上下文属性键。
     * <p>
     * 用于存储当前请求关联的转换任务实例集合，
     * 每个实例代表一次数据转换任务的运行时状态。
     * </p>
     */
    public static final String GATEWAY_CURRENT_TRANSFORM_TASK_INSTANCE_LIST = "gateway_current_transform_task_instance_list";

    /**
     * 当前客户端响应属性的上下文属性键。
     * <p>
     * 用于存储调用目标应用后返回的原始响应属性信息，
     * 如 HTTP 状态码、响应头等元数据。
     * </p>
     */
    public static final String GATEWAY_CURRENT_CLIENT_RESPONSE_ATTR = "gateway_current_client_response_attr";

    /**
     * 当前客户端响应数据列表的上下文属性键。
     * <p>
     * 用于存储调用目标应用后返回的响应体数据列表，
     * 供后续 ApiFilter 进行响应解析和处理。
     * </p>
     */
    public static final String GATEWAY_CURRENT_CLIENT_RESPONSE_DATA_LIST = "gateway_current_client_response_data_list";

    /**
     * 当前任务日志列表的上下文属性键。
     * <p>
     * 用于收集 ApiFilter 链路执行过程中产生的任务运行日志，
     * 最终通过 RabbitMQ 异步投递进行持久化存储。
     * </p>
     */
    public static final String GATEWAY_CURRENT_TASK_LOG_LIST = "gateway_current_task_log_list";

    /**
     * 当前请求命中的工作流运行上下文。
     */
    public static final String GATEWAY_WORKFLOW_RUNTIME_CONTEXT = "gateway_workflow_runtime_context";

    /**
     * 目标应用数据缓存键。
     * <p>
     * 用于缓存目标应用的配置信息（如认证方式、接口列表等），
     * 避免每次请求都查询数据库，提升热点链路性能。
     * </p>
     */
    public static final String GATEWAY_TARGET_APPLICATION_DATA_CACHE = "gateway_target_application_data_cache";

    /**
     * 目标 API 数据缓存键。
     * <p>
     * 用于缓存目标 API 的定义数据（如请求/响应字段结构、映射规则等），
     * 避免每次请求都查询数据库，提升热点链路性能。
     * </p>
     */
    public static final String GATEWAY_TARGET_API_DATA_CACHE = "gateway_target_api_data_cache";

    /**
     * 字段映射配置缓存键。
     * <p>
     * 用于缓存源 API 字段到目标 API 字段的映射关系，
     * 支持不同数据格式间的字段级转换。
     * </p>
     */
    public static final String GATEWAY_FIELD_MAPPING_CACHE = "gateway_field_mapping_cache";

    /**
     * 编译后字段映射计划缓存键。
     * <p>
     * 用于在同一次请求中缓存 {@code CompiledMappingPlan}，
     * 避免同一个 mappingId 重复编译字段映射计划。
     * </p>
     */
    public static final String GATEWAY_COMPILED_MAPPING_PLAN_CACHE = "gateway_compiled_mapping_plan_cache";

    /**
     * 目标环境变量缓存键。
     * <p>
     * 用于缓存目标应用的环境变量配置，
     * 如目标服务地址、端口、认证凭证等环境相关参数。
     * </p>
     */
    public static final String GATEWAY_TARGET_ENVIRONMENT_VARIABLE_CACHE = "gateway_target_environment_variable_cache";
}
