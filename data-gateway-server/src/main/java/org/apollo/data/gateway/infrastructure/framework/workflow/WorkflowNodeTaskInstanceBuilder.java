package org.apollo.data.gateway.infrastructure.framework.workflow;

import cn.hutool.core.net.url.UrlBuilder;
import cn.hutool.core.util.IdUtil;
import com.github.sparkzxl.core.json.JsonUtils;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.core.util.StrPool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRpcInvocation;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRpcRequest;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.mapping.CompiledMappingPlan;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingPlanCompiler;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingPlanExecutor;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.apollo.gateway.common.entity.ApiData;
import org.apollo.gateway.common.entity.ApplicationData;
import org.apollo.gateway.common.entity.HeaderData;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 工作流任务节点任务实例构造器。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowNodeTaskInstanceBuilder {

    private final TransformTaskRepository transformTaskRepository;
    private final ApplicationRepository applicationRepository;
    private final ApiRepository apiRepository;
    private final FieldMappingRepository fieldMappingRepository;
    private final MappingPlanCompiler mappingPlanCompiler;
    private final MappingPlanExecutor mappingPlanExecutor;
    private final DataSchemaDefinitionResolver dataSchemaDefinitionResolver;

    /**
     * 根据工作流实例与节点实例构造转换任务实例：解析绑定任务、组装目标应用与 API 信息并构建 RPC 调用。
     *
     * @param workflowInstance: 工作流实例
     * @param nodeInstance:     节点实例
     * @return 组装完成的转换任务实例文档
     */
    public TransformTaskInstanceDocument build(WorkflowInstanceDocument workflowInstance,
                                               WorkflowNodeInstanceDocument nodeInstance) {
        ArgumentAssert.notNull(workflowInstance, "工作流实例不能为空");
        ArgumentAssert.notNull(nodeInstance, "工作流任务节点实例不能为空");

        TransformTask transformTask = resolveTransformTask(nodeInstance);

        ApplicationData targetApplicationData = applicationRepository.getApplicationDataByAppId(transformTask.getTargetAppId());
        ApiData targetApiData = apiRepository.getApiDataByModelCode(transformTask.getTargetAppId(), transformTask.getTargetModelCode());
        ArgumentAssert.notNull(targetApplicationData, "目标应用信息不存在，appId: {}", transformTask.getTargetAppId());
        ArgumentAssert.notNull(targetApiData, "目标API信息不存在，appId: {}, modelCode: {}",
                transformTask.getTargetAppId(), transformTask.getTargetModelCode());

        TaskRpcInvocation invocation = buildInvocation(transformTask, targetApplicationData, targetApiData, workflowInstance);
        return buildInstance(workflowInstance, nodeInstance, invocation);
    }

    /**
     * 解析节点绑定的转换任务：优先按显式 taskId 查询，否则按 API 模型匹配默认任务。
     *
     * @param nodeInstance: 节点实例
     * @return 绑定的转换任务
     */
    private TransformTask resolveTransformTask(WorkflowNodeInstanceDocument nodeInstance) {
        if (StringUtils.isNotBlank(nodeInstance.getTaskId())) {
            TransformTask transformTask = transformTaskRepository.getByTaskId(nodeInstance.getTaskId());
            ArgumentAssert.notNull(transformTask, "工作流任务节点绑定的转换任务不存在");
            return transformTask;
        }
        ArgumentAssert.notEmpty(nodeInstance.getSourceModelCode(), "工作流任务节点未配置API模型");
        List<TransformTask> tasks = transformTaskRepository.listByModelCode(nodeInstance.getSourceModelCode());
        ArgumentAssert.notEmpty(tasks, "工作流任务节点API模型未匹配到可执行转换任务");
        return tasks.getFirst();
    }

    /**
     * 构建目标 API 的 RPC 调用描述：组装请求 URL、方法、头信息与经过转换/校验的请求体。
     *
     * @param transformTask:         转换任务，提供目标应用与请求转换配置
     * @param targetApplicationData: 目标应用信息，提供端点
     * @param targetApiData:         目标 API 信息，提供路径与方法
     * @param workflowInstance:      工作流实例，提供上下文数据
     * @return 组装完成的 RPC 调用描述
     */
    private TaskRpcInvocation buildInvocation(TransformTask transformTask,
                                              ApplicationData targetApplicationData,
                                              ApiData targetApiData,
                                              WorkflowInstanceDocument workflowInstance) {
        TaskRpcRequest rpcRequest = new TaskRpcRequest();
        rpcRequest.setUrl(buildApiUrl(targetApplicationData.getEndpoint(), targetApiData.getApiPath()));
        rpcRequest.setMethod(HttpMethod.valueOf(targetApiData.getRequestMethod()));
        rpcRequest.addHeader("appId", transformTask.getTargetAppId());
        addApiHeaders(rpcRequest, targetApiData.getHeaders());

        Object nodeInput = workflowInput(workflowInstance);
        Object targetBody = buildTargetBody(transformTask, targetApiData, nodeInput);
        rpcRequest.setBody(org.apollo.data.gateway.infrastructure.framework.resolver.RequestBodyDataResolver.of(
                targetBody, resolveBodyType(targetBody)));

        return new TaskRpcInvocation()
                .setTransformTask(transformTask)
                .setTargetApplicationData(targetApplicationData)
                .setTargetApiData(targetApiData)
                .setRpcRequest(rpcRequest);
    }

    /**
     * 构建目标请求体：按需执行字段映射转换，再按目标 API 数据定义做结构校验/补全。
     *
     * @param transformTask: 转换任务
     * @param targetApiData: 目标 API 信息，提供请求数据定义
     * @param nodeInput:     节点输入数据
     * @return 转换与校验后的目标请求体
     */
    private Object buildTargetBody(TransformTask transformTask, ApiData targetApiData, Object nodeInput) {
        Object body = nodeInput;
        if (Boolean.TRUE.equals(transformTask.getRequestTransform())) {
            List<FieldMapping> fieldMappings = fieldMappingRepository.listByMappingId(transformTask.getRequestMappingId());
            ArgumentAssert.notEmpty(fieldMappings, "{}请求数据转换已开启，缺失字段映射关系，请检查配置", transformTask.getTaskName());
            CompiledMappingPlan mappingPlan = mappingPlanCompiler.compile(transformTask.getRequestMappingId(), fieldMappings);
            body = mappingPlanExecutor.execute(nodeInput, resolveBodyType(nodeInput), mappingPlan);
        }
        String requestDataDefinition = targetApiData.getRequestDataDefinition();
        if (StringUtils.isNotBlank(requestDataDefinition)) {
            return dataSchemaDefinitionResolver.handleRequestDataDefinitionResult(requestDataDefinition, body);
        }
        return body;
    }

    /**
     * 组装转换任务实例文档：填充标识、目标信息、请求/响应结构定义与源/目标数据快照。
     *
     * @param workflowInstance: 工作流实例，提供上下文数据
     * @param nodeInstance:     节点实例，提供输入与重试信息
     * @param invocation:       RPC 调用描述
     * @return 组装完成的转换任务实例文档
     */
    private TransformTaskInstanceDocument buildInstance(WorkflowInstanceDocument workflowInstance,
                                                        WorkflowNodeInstanceDocument nodeInstance,
                                                        TaskRpcInvocation invocation) {
        TransformTask transformTask = invocation.getTransformTask();
        ApiData targetApiData = invocation.getTargetApiData();
        TaskRpcRequest rpcRequest = invocation.getRpcRequest();

        TransformTaskInstanceDocument instance = new TransformTaskInstanceDocument();
        instance.setId(IdUtil.getSnowflakeNextId());
        instance.setTenantId(nodeInstance.getTenantId());
        instance.setTaskId(transformTask.getTaskId());
        instance.setTaskName(transformTask.getTaskName());
        instance.setRpcType(targetApiData.getRpcType());
        instance.setRequestUrl(rpcRequest.getUrl());
        instance.setRequestFormat(targetApiData.getRequestFormat());
        instance.setRequestMethod(targetApiData.getRequestMethod());
        if (rpcRequest.getHeaders() != null && !rpcRequest.getHeaders().isEmpty()) {
            String headersJson = JsonUtils.getJson().toJson(rpcRequest.getHeaders());
            instance.setRequestHeaders(headersJson);
            instance.setTargetHeaders(headersJson);
        }
        instance.setSourceModelCode(transformTask.getSourceModelCode());
        instance.setSourceModelName(transformTask.getSourceModelName());
        instance.setTargetAppName(transformTask.getTargetAppName());
        instance.setTargetModelCode(transformTask.getTargetModelCode());
        instance.setTargetModelName(transformTask.getTargetModelName());
        instance.setTargetResponseStructureDefinition(targetApiData.getResponseStructureDefinition());
        instance.setRetryCount(nodeInstance.getRetryCount() == null ? 0 : nodeInstance.getRetryCount());
        instance.setMaxRetries(transformTask.getMaxRetries());
        instance.setStatus(TaskStatusEnum.IN_HAND.getCode());
        Object sourceData = workflowInput(workflowInstance);
        instance.setSourceData(JsonUtils.getJson().toJson(sourceData));
        instance.setSourceDecryptData(JsonUtils.getJson().toJson(sourceData));
        Object body = rpcRequest.getBody() == null ? null : rpcRequest.getBody().getBody();
        instance.setTargetDecryptData(JsonUtils.getJson().toJson(body));
        instance.setTargetData(JsonUtils.getJson().toJson(body));
        return instance;
    }

    private Object workflowInput(WorkflowInstanceDocument workflowInstance) {
        return workflowInstance.getContextData() == null ? Map.of() : workflowInstance.getContextData();
    }

    /**
     * 拼接目标 API 完整 URL：路径已是绝对地址时原样返回，否则拼接应用端点与 API 路径。
     *
     * @param endpoint: 应用端点地址
     * @param apiPath:  API 路径
     * @return 完整请求 URL
     */
    private String buildApiUrl(String endpoint, String apiPath) {
        if (Strings.CS.startsWithAny(apiPath, StrPool.HTTP, StrPool.HTTPS)) {
            return apiPath;
        }
        return UrlBuilder.of(endpoint)
                .addPath(apiPath)
                .build();
    }

    /**
     * 将 API 配置的默认头信息追加到 RPC 请求。
     *
     * @param request: RPC 请求
     * @param headers: 头信息列表
     */
    private void addApiHeaders(TaskRpcRequest request, List<HeaderData> headers) {
        if (CollectionUtils.isEmpty(headers)) {
            return;
        }
        for (HeaderData header : headers) {
            request.addHeader(header.getHeaderKey(), header.getHeaderValue());
        }
    }

    /**
     * 按数据形态解析请求体类型：列表为 JSON_ARRAY，其余为 JSON 对象。
     *
     * @param body: 请求体数据
     * @return 对应的结构字段类型
     */
    private SchemaFieldTypeEnum resolveBodyType(Object body) {
        if (body instanceof List<?>) {
            return SchemaFieldTypeEnum.JSON_ARRAY;
        }
        return SchemaFieldTypeEnum.JSON;
    }
}
