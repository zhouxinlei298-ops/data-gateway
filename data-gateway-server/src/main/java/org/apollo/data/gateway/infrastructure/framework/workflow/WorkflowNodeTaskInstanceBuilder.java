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
 * 工作流节点任务实例构造器。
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

    public TransformTaskInstanceDocument build(WorkflowInstanceDocument workflowInstance,
                                               WorkflowNodeInstanceDocument nodeInstance) {
        ArgumentAssert.notNull(workflowInstance, "工作流实例不能为空");
        ArgumentAssert.notNull(nodeInstance, "工作流节点实例不能为空");

        TransformTask transformTask = resolveTransformTask(nodeInstance);

        ApplicationData targetApplicationData = applicationRepository.getApplicationDataByAppId(transformTask.getTargetAppId());
        ApiData targetApiData = apiRepository.getApiDataByModelCode(transformTask.getTargetAppId(), transformTask.getTargetModelCode());
        ArgumentAssert.notNull(targetApplicationData, "目标应用信息不存在，appId: {}", transformTask.getTargetAppId());
        ArgumentAssert.notNull(targetApiData, "目标API信息不存在，appId: {}, modelCode: {}",
                transformTask.getTargetAppId(), transformTask.getTargetModelCode());

        TaskRpcInvocation invocation = buildInvocation(transformTask, targetApplicationData, targetApiData, nodeInstance);
        return buildInstance(workflowInstance, nodeInstance, invocation);
    }

    private TransformTask resolveTransformTask(WorkflowNodeInstanceDocument nodeInstance) {
        if (StringUtils.isNotBlank(nodeInstance.getTaskId())) {
            TransformTask transformTask = transformTaskRepository.getByTaskId(nodeInstance.getTaskId());
            ArgumentAssert.notNull(transformTask, "工作流节点绑定的转换任务不存在");
            return transformTask;
        }
        ArgumentAssert.notEmpty(nodeInstance.getSourceModelCode(), "工作流节点未配置API模型");
        List<TransformTask> tasks = transformTaskRepository.listByModelCode(nodeInstance.getSourceModelCode());
        ArgumentAssert.notEmpty(tasks, "工作流节点API模型未匹配到可执行转换任务");
        return tasks.getFirst();
    }

    private TaskRpcInvocation buildInvocation(TransformTask transformTask,
                                              ApplicationData targetApplicationData,
                                              ApiData targetApiData,
                                              WorkflowNodeInstanceDocument nodeInstance) {
        TaskRpcRequest rpcRequest = new TaskRpcRequest();
        rpcRequest.setUrl(buildApiUrl(targetApplicationData.getEndpoint(), targetApiData.getApiPath()));
        rpcRequest.setMethod(HttpMethod.valueOf(targetApiData.getRequestMethod()));
        rpcRequest.addHeader("appId", transformTask.getTargetAppId());
        addApiHeaders(rpcRequest, targetApiData.getHeaders());

        Object nodeInput = nodeInstance.getInput() == null ? Map.of() : nodeInstance.getInput();
        Object targetBody = buildTargetBody(transformTask, targetApiData, nodeInput);
        rpcRequest.setBody(org.apollo.data.gateway.infrastructure.framework.resolver.RequestBodyDataResolver.of(
                targetBody, resolveBodyType(targetBody)));

        return new TaskRpcInvocation()
                .setTransformTask(transformTask)
                .setTargetApplicationData(targetApplicationData)
                .setTargetApiData(targetApiData)
                .setRpcRequest(rpcRequest);
    }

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
        instance.setSourceData(JsonUtils.getJson().toJson(workflowInstance.getContextData()));
        instance.setSourceDecryptData(JsonUtils.getJson().toJson(nodeInstance.getInput()));
        Object body = rpcRequest.getBody() == null ? null : rpcRequest.getBody().getBody();
        instance.setTargetDecryptData(JsonUtils.getJson().toJson(body));
        instance.setTargetData(JsonUtils.getJson().toJson(body));
        return instance;
    }

    private String buildApiUrl(String endpoint, String apiPath) {
        if (Strings.CS.startsWithAny(apiPath, StrPool.HTTP, StrPool.HTTPS)) {
            return apiPath;
        }
        return UrlBuilder.of(endpoint)
                .addPath(apiPath)
                .build();
    }

    private void addApiHeaders(TaskRpcRequest request, List<HeaderData> headers) {
        if (CollectionUtils.isEmpty(headers)) {
            return;
        }
        for (HeaderData header : headers) {
            request.addHeader(header.getHeaderKey(), header.getHeaderValue());
        }
    }

    private SchemaFieldTypeEnum resolveBodyType(Object body) {
        if (body instanceof List<?>) {
            return SchemaFieldTypeEnum.JSON_ARRAY;
        }
        return SchemaFieldTypeEnum.JSON;
    }
}
