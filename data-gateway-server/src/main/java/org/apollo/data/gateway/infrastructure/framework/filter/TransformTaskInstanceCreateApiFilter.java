package org.apollo.data.gateway.infrastructure.framework.filter;

import cn.hutool.core.util.IdUtil;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.json.JSON;
import com.github.sparkzxl.core.json.JsonUtils;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRpcInvocation;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRpcRequest;
import org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.TaskBodyRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.executor.DataTransformExecutor;
import org.apollo.data.gateway.infrastructure.framework.executor.DataTransformExecutorFactory;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.apollo.data.gateway.infrastructure.framework.resolver.RequestBodyDataResolver;
import org.apollo.data.gateway.infrastructure.framework.utils.ServerRequestUtils;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowMetricsService;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeContext;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeContext;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeProgressService;
import org.apollo.gateway.common.entity.ApiData;
import org.apollo.gateway.common.entity.ApplicationData;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 数据转换任务准备过滤器，链路中第五个执行的过滤器，负责查询转换任务配置、执行请求转换、创建任务实例。
 * <p>
 * 本过滤器是 ApiFilterChain 中数据转换阶段的核心入口，主要完成以下职责：
 * <ol>
 *   <li>根据当前请求的 appId 和 modelCode 查询关联的 TransformTask 配置列表</li>
 *   <li>通过 DataTransformExecutorFactory 获取对应的转换执行器，对每个任务执行请求转换，生成 TaskRequest</li>
 *   <li>将 TaskRequest 列表转换为 TransformTaskInstanceDocument 列表，包含完整的任务实例元信息（请求头、响应结构定义、源数据、目标数据等）</li>
 *   <li>将任务实例列表和目标请求数据列表存入 ServerApiDataExchange 上下文，供后续过滤器（RPC执行、持久化、响应处理）使用</li>
 * </ol>
 * <p>
 * 设计意图：将任务查询、请求转换、实例构建等 CPU 密集型操作集中在同一个过滤器中，
 * 通过 {@link ApiFilterExecutionSupport#runBlocking} 调度到 boundedElastic 线程池执行，避免阻塞 Netty EventLoop 线程。
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Slf4j
@Component
public class TransformTaskInstanceCreateApiFilter implements ApiFilter, Ordered {
    private static final JSON JSON = JsonUtils.getJson();

    @Autowired
    private TransformTaskRepository transformTaskRepository;
    @Autowired
    private DataTransformExecutorFactory dataTransformExecutorFactory;
    @Autowired
    private DataSchemaDefinitionResolver dataSchemaDefinitionResolver;
    @Autowired
    private MongoTemplate mongoTemplate;
    @Autowired
    private WorkflowMetricsService metricsService;

    /**
     * 执行过滤器核心逻辑：查询转换任务配置、执行请求转换、创建任务实例并存入上下文。
     * <p>
     * 整个操作通过 {@link ApiFilterExecutionSupport#runBlocking} 调度到 boundedElastic 线程池，
     * 执行完毕后继续调用下游过滤器链。
     *
     * @param exchange 服务端API数据交换上下文，包含请求参数和属性存储
     * @param chain    过滤器链，用于继续执行后续过滤器
     * @return {@link Mono}&lt;Object&gt; 异步执行结果，由下游过滤器链决定最终返回值
     */
    @Override
    public Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        // 工作流重复触发：跳过任务创建，直接放行后续过滤器
        WorkflowRuntimeContext workflowContext = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        if (workflowContext != null && workflowContext.isDuplicate()) {
            return chain.filter(exchange);
        }
        return ApiFilterExecutionSupport.runBlocking(() -> {
            // ===== 1. 查询转换任务配置并执行请求转换 =====
            ApplicationAPIData applicationApiData = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA);
            ArgumentAssert.notNull(applicationApiData, "API请求上下文数据不能为空");
            RequestDataParam requestDataParam = exchange.getRequestDataParam();
            String modelCode = requestDataParam.getCode();
            ApplicationData applicationData = applicationApiData.getApplicationData();
            List<TransformTask> transformTaskList = resolveTransformTasks(exchange, applicationData.getAppId(), modelCode);
            ArgumentAssert.notNull(transformTaskList, "抱歉，该功能暂时还不能使用。请联系管理员了解详情，谢谢！");

            List<TaskRpcInvocation> taskRpcInvocationList = transformTaskList.stream()
                    .map(transformTask -> {
                        DataTransformExecutor executor = dataTransformExecutorFactory.getRequestExecutor(transformTask);
                        return executor.transformRequest(exchange, applicationApiData, transformTask);
                    })
                    .collect(Collectors.toList());

            // ===== 2. 将 TaskRequest 转换为 TransformTaskInstanceDocument =====
            log.info("开始构建任务实例列表，任务请求数量: {}", taskRpcInvocationList.size());
            List<TransformTaskInstanceDocument> transformTaskInstanceList = taskRpcInvocationList.stream()
                    .map(invocation -> buildTransformTaskInstance(exchange, invocation))
                    .collect(Collectors.toList());
            bindWorkflowNodeInstance(exchange, transformTaskInstanceList);
            log.info("任务实例列表构建完成，任务实例数量: {}", transformTaskInstanceList.size());

            // 将任务实例列表存入上下文，供后续过滤器使用
            exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_TRANSFORM_TASK_INSTANCE_LIST, transformTaskInstanceList);
            // 保留 TaskRpcInvocation 列表，供响应处理和统计过滤器使用
            exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_TASK_RPC_INVOCATION_LIST, taskRpcInvocationList);
        }).then(Mono.defer(() -> chain.filter(exchange)));
    }

    /**
     * 构建数据转换任务实例
     * 将TaskRequest转换为TransformTaskInstance，包含任务的完整信息
     *
     * @param exchange   请求上下文
     * @param invocation 任务RPC调用上下文
     * @return 数据转换任务实例
     */
    private TransformTaskInstanceDocument buildTransformTaskInstance(ServerApiDataExchange exchange, TaskRpcInvocation invocation) {
        // 创建实例并生成唯一ID
        TransformTaskInstanceDocument transformTaskInstance = new TransformTaskInstanceDocument();
        transformTaskInstance.setId(IdUtil.getSnowflakeNextId());
        transformTaskInstance.setTenantId(RequestLocalContextHolder.getTenantId());

        // 提取任务和API信息
        TransformTask transformTask = invocation.getTransformTask();
        ApiData targetApiData = invocation.getTargetApiData();
        TaskRpcRequest taskRpcRequest = invocation.getRpcRequest();

        // 分步设置实例属性
        setBasicInfo(transformTaskInstance, transformTask, targetApiData, taskRpcRequest);
        setRequestHeaders(transformTaskInstance, taskRpcRequest, exchange);
        setResponseDefinition(transformTaskInstance, targetApiData);
        setSourceAndTargetData(transformTaskInstance, exchange, invocation, targetApiData);
        setStatus(transformTaskInstance);

        return transformTaskInstance;
    }

    private List<TransformTask> resolveTransformTasks(ServerApiDataExchange exchange, String appId, String modelCode) {
        WorkflowRuntimeContext workflowContext = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        if (workflowContext != null && workflowContext.getCurrentNode() != null) {
            List<TransformTask> tasks = transformTaskRepository.listByAppIdAndModelCode(
                    appId, workflowContext.getCurrentNode().getSourceModelCode());
            if (CollectionUtils.isEmpty(tasks)) {
                tasks = transformTaskRepository.listByModelCode(workflowContext.getCurrentNode().getSourceModelCode());
            }
            ArgumentAssert.notEmpty(tasks, "工作流当前节点未匹配到可执行转换任务");
            return tasks;
        }
        return transformTaskRepository.listByAppIdAndModelCode(appId, modelCode);
    }

    private void bindWorkflowNodeInstance(ServerApiDataExchange exchange, List<TransformTaskInstanceDocument> taskInstances) {
        WorkflowRuntimeContext workflowContext = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        if (workflowContext == null || workflowContext.isStartNodeRequest() || workflowContext.getCurrentNodeInstance() == null) {
            return;
        }
        TransformTaskInstanceDocument taskInstance = taskInstances.stream()
                .filter(instance -> workflowContext.getCurrentNode().getSourceModelCode().equals(instance.getSourceModelCode()))
                .findFirst()
                .orElse(null);
        ArgumentAssert.notNull(taskInstance, "工作流当前节点未生成可绑定的任务实例");
        long modified = mongoTemplate.updateFirst(
                        new Query(Criteria.where("workflowInstanceId").is(workflowContext.getWorkflowInstanceId())
                                .and("nodeKey").is(workflowContext.getCurrentNode().getNodeKey())
                                .and("status").is(WorkflowRuntimeProgressService.NODE_STATUS_READY)),
                        new Update()
                                .set("status", WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                                .set("transformTaskInstanceId", taskInstance.getId())
                                .set("startedAt", LocalDateTime.now())
                                .set("updatedAt", LocalDateTime.now()),
                        org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument.class)
                .getModifiedCount();
        if (modified == 0) {
            metricsService.recordIdempotentConflict("mongo");
        }
        ArgumentAssert.isTrue(modified > 0, "工作流当前节点已被处理，请勿重复提交");
    }

    /**
     * 设置基本信息
     * 包括租户、任务、API、重试等基本信息
     *
     * @param instance       任务实例
     * @param task           转换任务
     * @param apiData        目标API数据
     * @param taskRpcRequest 任务RPC请求数据
     */
    private void setBasicInfo(TransformTaskInstanceDocument instance, TransformTask task, ApiData apiData, TaskRpcRequest taskRpcRequest) {
        // 租户和分区信息
        instance.setTenantId(task.getTenantId());

        // 任务信息
        instance.setTaskId(task.getTaskId());
        instance.setTaskName(task.getTaskName());

        // RPC类型和请求信息
        instance.setRpcType(apiData.getRpcType());
        instance.setRequestUrl(taskRpcRequest.getUrl());
        instance.setRequestFormat(apiData.getRequestFormat());
        instance.setRequestMethod(apiData.getRequestMethod());

        // 源和目标模型信息
        instance.setSourceModelCode(task.getSourceModelCode());
        instance.setSourceModelName(task.getSourceModelName());
        instance.setTargetAppName(task.getTargetAppName());
        instance.setTargetModelCode(task.getTargetModelCode());
        instance.setTargetModelName(task.getTargetModelName());

        // 重试配置
        instance.setRetryCount(0);
        instance.setMaxRetries(task.getMaxRetries());
    }

    /**
     * 设置请求头
     * 将原始请求头和目标请求头分别存储
     *
     * @param instance       任务实例
     * @param taskRpcRequest 任务请求数据（目标请求）
     * @param exchange       请求上下文
     */
    private void setRequestHeaders(TransformTaskInstanceDocument instance, TaskRpcRequest taskRpcRequest, ServerApiDataExchange exchange) {
        // 设置目标请求头（发送到目标API的请求头）
        if (MapUtils.isNotEmpty(taskRpcRequest.getHeaders())) {
            String targetHeadersJson = JSON.toJson(taskRpcRequest.getHeaders());
            instance.setRequestHeaders(targetHeadersJson);
            instance.setTargetHeaders(targetHeadersJson);
        }

        // 设置原始请求头（来自客户端的HTTP请求头）
        Map<String, String> originalHeaders = extractOriginalHeaders(exchange);
        if (MapUtils.isNotEmpty(originalHeaders)) {
            instance.setOriginalHeaders(JSON.toJson(originalHeaders));
        }
    }

    /**
     * 从HTTP请求中提取原始请求头
     *
     * @param exchange 请求上下文
     * @return 原始请求头Map
     */
    private Map<String, String> extractOriginalHeaders(ServerApiDataExchange exchange) {
        return ServerRequestUtils.extractHeaders(exchange.getRequest());
    }

    /**
     * 设置响应结构定义
     * 保存目标API的响应结构定义，用于后续响应解析
     *
     * @param instance 任务实例
     * @param apiData  目标API数据
     */
    private void setResponseDefinition(TransformTaskInstanceDocument instance, ApiData apiData) {
        String targetResponseStructureDefinition = apiData.getResponseStructureDefinition();
        ArgumentAssert.notEmpty(targetResponseStructureDefinition, "响应结构定义未设置");
        instance.setTargetResponseStructureDefinition(targetResponseStructureDefinition);
    }

    /**
     * 设置源数据和目标数据
     * 包括原始请求数据、解密数据、转换后的目标数据
     *
     * @param instance   任务实例
     * @param exchange   请求上下文
     * @param invocation 任务RPC调用上下文
     * @param apiData    目标API数据
     */
    private void setSourceAndTargetData(TransformTaskInstanceDocument instance,
                                        ServerApiDataExchange exchange,
                                        TaskRpcInvocation invocation,
                                        ApiData apiData) {
        RequestDataParam requestDataParam = exchange.getRequestDataParam();
        TaskRpcRequest taskRpcRequest = invocation.getRpcRequest();

        // 设置原始请求数据（JSON格式）
        instance.setSourceData(JsonUtils.getJson().toJson(requestDataParam));

        // 设置源解密数据（原始请求体解密后的数据）
        instance.setSourceDecryptData(RequestBodyDataResolver.convertBodyToString(taskRpcRequest.getBody(TaskBodyRoleEnum.ORIGINAL_DECRYPT)));

        // 设置目标解密数据（转换后请求体的数据）
        instance.setTargetDecryptData(RequestBodyDataResolver.convertBodyToString(taskRpcRequest.getBody()));

        // 解析并设置目标数据（根据目标API的请求结构定义解析）
        String requestStructureDefinition = apiData.getRequestStructureDefinition();
        ArgumentAssert.notEmpty(requestStructureDefinition, "API接口【{}】请求结构定义不能为空", apiData.getApiName());
        Map<String, Object> requestStructureData = dataSchemaDefinitionResolver.resolver2RequestStructureData(
                requestStructureDefinition, requestDataParam, invocation, exchange);
        instance.setTargetData(JsonUtils.getJson().toJson(requestStructureData));
    }

    /**
     * 设置任务状态
     * 初始化为"处理中"状态
     *
     * @param instance 任务实例
     */
    private void setStatus(TransformTaskInstanceDocument instance) {
        instance.setStatus(TaskStatusEnum.IN_HAND.getCode());
    }

    /**
     * 获取过滤器的执行顺序。
     * <p>
     * 返回 {@link SortedApiEnum#TRANSFORM_TASK_INSTANCE_CREATE_FILTER} 对应的排序值，
     * 确保本过滤器在过滤器链中按第五个顺序执行。
     *
     * @return 过滤器的排序值
     */
    @Override
    public int getOrder() {
        return SortedApiEnum.TRANSFORM_TASK_INSTANCE_CREATE_FILTER.getOrder();
    }
}
