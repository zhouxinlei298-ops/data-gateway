package org.apollo.data.gateway.domain.service.task;

import com.github.sparkzxl.core.base.result.R;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.support.ArgumentException;
import com.mongodb.client.result.UpdateResult;
import org.apollo.data.gateway.domain.model.dto.task.TaskInstanceExecuteDTO;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskLogRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeRecordDocument;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.datasource.DataSourceFactory;
import org.apollo.data.gateway.infrastructure.framework.datasource.RpcExecutor;
import org.apollo.data.gateway.infrastructure.framework.datasource.mapping.HttpStatement;
import org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowMetricsService;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeProgressService;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.bson.Document;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class TaskInstanceExecuteServiceImplTest {

    @BeforeEach
    void setUp() {
        // executeData 的租户校验依赖管理面租户上下文，测试统一以 tenant-1 发起
        RequestLocalContextHolder.setTenantId("tenant-1");
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
        RequestLocalContextHolder.remove();
    }

    @Test
    void executeDataProgressesBoundWorkflowNodeByExistingTaskInstance() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("127.0.0.1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        TransformTaskRepository transformTaskRepository = mock(TransformTaskRepository.class);
        TransformTaskLogRepository transformTaskLogRepository = mock(TransformTaskLogRepository.class);
        ApiRepository apiRepository = mock(ApiRepository.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        DataSourceFactory dataSourceFactory = mock(DataSourceFactory.class);
        RpcExecutor rpcExecutor = mock(RpcExecutor.class);
        DataSchemaDefinitionResolver dataSchemaDefinitionResolver = mock(DataSchemaDefinitionResolver.class);

        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument()
                .setTenantId("tenant-1")
                .setTaskId("task-1")
                .setRequestMethod("POST")
                .setRetryCount(0);
        taskInstance.setId(1002L);
        when(mongoTemplate.findOne(any(Query.class), eq(TransformTaskInstanceDocument.class))).thenReturn(taskInstance);
        when(transformTaskRepository.getByTaskId("task-1")).thenReturn(new TransformTask()
                .setTaskId("task-1")
                .setTargetAppId("target-app-id")
                .setTargetAppName("target-app")
                .setTargetModelCode("target-model")
                .setTargetModelName("目标模型"));
        when(apiRepository.getApiByModelCode("target-app-id", "target-model")).thenReturn(new Api()
                .setResponseResultSchema("response-schema"));
        when(dataSourceFactory.getExecutor(RpcTypeEnum.HTTP)).thenReturn(rpcExecutor);
        when(rpcExecutor.exec(eq("target-app"), any(HttpStatement.class), any(Map.class), any(Map.class)))
                .thenReturn(Mono.just("{\"success\":true}"));
        when(dataSchemaDefinitionResolver.resolveResponseModel(eq("response-schema"), any(Map.class)))
                .thenReturn(R.success(Boolean.TRUE));

        WorkflowNodeInstanceDocument runningNode = new WorkflowNodeInstanceDocument()
                .setTenantId("tenant-1")
                .setWorkflowInstanceId("wf-001")
                .setNodeKey("project_confirm")
                .setNodeType("TASK")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                .setCurrentTaskInstanceId(1002L);
        WorkflowNodeInstanceDocument successNode = new WorkflowNodeInstanceDocument()
                .setTenantId("tenant-1")
                .setWorkflowInstanceId("wf-001")
                .setNodeKey("project_confirm")
                .setNodeType("TASK")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS)
                .setCurrentTaskInstanceId(1002L);
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(runningNode);
        WorkflowNodeRecordDocument nodeRecord = new WorkflowNodeRecordDocument()
                .setTenantId("tenant-1")
                .setWorkflowInstanceId("wf-001")
                .setNodeKey("project_confirm")
                .setNodeType("TASK")
                .setWorkflowNodeInstanceId(2001L)
                .setTaskInstanceId(1002L);
        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeRecordDocument.class))).thenReturn(List.of(nodeRecord));
        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(List.of(successNode));
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(TransformTaskInstanceDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(WorkflowInstanceDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));

        TaskInstanceExecuteServiceImpl service = new TaskInstanceExecuteServiceImpl(
                transformTaskRepository, transformTaskLogRepository, apiRepository);
        ReflectionTestUtils.setField(service, "dataSourceFactory", dataSourceFactory);
        ReflectionTestUtils.setField(service, "dataSchemaDefinitionResolver", dataSchemaDefinitionResolver);
        ReflectionTestUtils.setField(service, "mongoTemplate", mongoTemplate);
        ReflectionTestUtils.setField(service, "workflowRuntimeProgressService",
                new WorkflowRuntimeProgressService(mongoTemplate, mock(WorkflowMetricsService.class)));

        R<Boolean> result = service.executeData(new TaskInstanceExecuteDTO()
                .setId(1002L)
                .setRpcType("http")
                .setRequestUrl("https://target.example/project/confirm")
                .setRequestHeaders("{}")
                .setTargetData("{\"projectCode\":\"PRJ-2026-001\"}"));

        assertThat(result.isSuccess()).isTrue();
        assertThat(taskInstance.getStatus()).isEqualTo(TaskStatusEnum.SUCCESS.getCode());
        ArgumentCaptor<Query> queryCaptor = ArgumentCaptor.forClass(Query.class);
        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate, atLeastOnce()).updateFirst(queryCaptor.capture(), updateCaptor.capture(), any(Class.class));
        assertThat(queryCaptor.getAllValues())
                .map(query -> query.getQueryObject().toJson())
                .noneSatisfy(queryJson -> assertThat(queryJson).contains("\"nodeKey\": \"project_confirm\""));
        assertThat(updateCaptor.getAllValues())
                .anySatisfy(update -> assertThat(statusOf(update)).isEqualTo(WorkflowRuntimeProgressService.INSTANCE_STATUS_SUCCESS));
    }

    @Test
    void executeDataFailureSyncsErrorInfoToWorkflowNodeInstance() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("127.0.0.1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        TransformTaskRepository transformTaskRepository = mock(TransformTaskRepository.class);
        TransformTaskLogRepository transformTaskLogRepository = mock(TransformTaskLogRepository.class);
        ApiRepository apiRepository = mock(ApiRepository.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        DataSourceFactory dataSourceFactory = mock(DataSourceFactory.class);
        RpcExecutor rpcExecutor = mock(RpcExecutor.class);
        DataSchemaDefinitionResolver dataSchemaDefinitionResolver = mock(DataSchemaDefinitionResolver.class);

        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument()
                .setTenantId("tenant-1")
                .setTaskId("task-1")
                .setRequestMethod("POST")
                .setRetryCount(0);
        taskInstance.setId(1002L);
        when(mongoTemplate.findOne(any(Query.class), eq(TransformTaskInstanceDocument.class))).thenReturn(taskInstance);
        when(transformTaskRepository.getByTaskId("task-1")).thenReturn(new TransformTask()
                .setTaskId("task-1")
                .setTargetAppId("target-app-id")
                .setTargetAppName("target-app")
                .setTargetModelCode("target-model")
                .setTargetModelName("目标模型"));
        when(apiRepository.getApiByModelCode("target-app-id", "target-model")).thenReturn(new Api()
                .setResponseResultSchema("response-schema"));
        when(dataSourceFactory.getExecutor(RpcTypeEnum.HTTP)).thenReturn(rpcExecutor);
        when(rpcExecutor.exec(eq("target-app"), any(HttpStatement.class), any(Map.class), any(Map.class)))
                .thenReturn(Mono.just("{\"success\":false,\"code\":\"A0415\",\"message\":\"缺少必填字段\"}"));
        when(dataSchemaDefinitionResolver.resolveResponseModel(eq("response-schema"), any(Map.class)))
                .thenReturn(R.failDetail("A0415", "缺少必填字段"));

        WorkflowNodeInstanceDocument runningNode = new WorkflowNodeInstanceDocument()
                .setTenantId("tenant-1")
                .setWorkflowInstanceId("wf-001")
                .setNodeKey("project_confirm")
                .setNodeType("TASK")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                .setCurrentTaskInstanceId(1002L);
        WorkflowNodeInstanceDocument failedNode = new WorkflowNodeInstanceDocument()
                .setTenantId("tenant-1")
                .setWorkflowInstanceId("wf-001")
                .setNodeKey("project_confirm")
                .setNodeType("TASK")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_FAILED)
                .setCurrentTaskInstanceId(1002L);
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(runningNode);
        WorkflowNodeRecordDocument nodeRecord = new WorkflowNodeRecordDocument()
                .setTenantId("tenant-1")
                .setWorkflowInstanceId("wf-001")
                .setNodeKey("project_confirm")
                .setNodeType("TASK")
                .setWorkflowNodeInstanceId(2001L)
                .setTaskInstanceId(1002L);
        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeRecordDocument.class))).thenReturn(List.of(nodeRecord));
        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(List.of(failedNode));
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(TransformTaskInstanceDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(WorkflowInstanceDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));

        TaskInstanceExecuteServiceImpl service = new TaskInstanceExecuteServiceImpl(
                transformTaskRepository, transformTaskLogRepository, apiRepository);
        ReflectionTestUtils.setField(service, "dataSourceFactory", dataSourceFactory);
        ReflectionTestUtils.setField(service, "dataSchemaDefinitionResolver", dataSchemaDefinitionResolver);
        ReflectionTestUtils.setField(service, "mongoTemplate", mongoTemplate);
        ReflectionTestUtils.setField(service, "workflowRuntimeProgressService",
                new WorkflowRuntimeProgressService(mongoTemplate, mock(WorkflowMetricsService.class)));

        R<Boolean> result = service.executeData(new TaskInstanceExecuteDTO()
                .setId(1002L)
                .setRpcType("http")
                .setRequestUrl("https://target.example/project/confirm")
                .setRequestHeaders("{}")
                .setTargetData("{\"projectCode\":\"PRJ-2026-001\"}"));

        assertThat(result.isSuccess()).isFalse();
        assertThat(taskInstance.getStatus()).isEqualTo(TaskStatusEnum.FAILED.getCode());
        ArgumentCaptor<Query> queryCaptor = ArgumentCaptor.forClass(Query.class);
        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate, atLeastOnce()).updateFirst(queryCaptor.capture(), updateCaptor.capture(), any(Class.class));
        assertThat(queryCaptor.getAllValues())
                .map(query -> query.getQueryObject().toJson())
                .noneSatisfy(queryJson -> assertThat(queryJson).contains("\"nodeKey\": \"project_confirm\""));
        assertThat(updateCaptor.getAllValues())
                .anySatisfy(update -> assertThat(errorCodeOf(update)).isEqualTo("A0415"))
                .anySatisfy(update -> assertThat(errorMessageOf(update)).isEqualTo("缺少必填字段"));
    }

    @Test
    void executeDataRejectsForeignTenantInstance() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("127.0.0.1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        TransformTaskRepository transformTaskRepository = mock(TransformTaskRepository.class);
        TransformTaskLogRepository transformTaskLogRepository = mock(TransformTaskLogRepository.class);
        ApiRepository apiRepository = mock(ApiRepository.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);

        // 租户上下文为 tenant-1，按 id+tenantId 条件查询未命中任何实例（模拟使用其他租户实例 ID 越权探测）
        when(mongoTemplate.findOne(any(Query.class), eq(TransformTaskInstanceDocument.class))).thenReturn(null);

        TaskInstanceExecuteServiceImpl service = new TaskInstanceExecuteServiceImpl(
                transformTaskRepository, transformTaskLogRepository, apiRepository);
        ReflectionTestUtils.setField(service, "mongoTemplate", mongoTemplate);

        assertThatThrownBy(() -> service.executeData(new TaskInstanceExecuteDTO()
                .setId(1002L)
                .setRpcType("http")
                .setRequestUrl("https://target.example/project/confirm")
                .setRequestHeaders("{}")
                .setTargetData("{}")))
                .isInstanceOf(ArgumentException.class)
                .hasMessage("任务实例不存在");
        // 越权拒绝后不得继续读取任务配置、日志仓储或发起 RPC
        verify(transformTaskRepository, never()).getByTaskId(any());
        verifyNoInteractions(transformTaskLogRepository, apiRepository);
    }

    @Test
    void executeDataRejectsRerunWhenStatusNotPendingOrFailed() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("127.0.0.1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        TransformTaskRepository transformTaskRepository = mock(TransformTaskRepository.class);
        TransformTaskLogRepository transformTaskLogRepository = mock(TransformTaskLogRepository.class);
        ApiRepository apiRepository = mock(ApiRepository.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        DataSourceFactory dataSourceFactory = mock(DataSourceFactory.class);

        // 实例已成功（status=3），CAS {1,4}→2 不命中（modifiedCount=0），SUCCESS 拒绝重跑
        TransformTaskInstanceDocument succeededInstance = new TransformTaskInstanceDocument()
                .setTenantId("tenant-1")
                .setTaskId("task-1")
                .setRequestMethod("POST")
                .setStatus(TaskStatusEnum.SUCCESS.getCode())
                .setRetryCount(1);
        succeededInstance.setId(1002L);
        when(mongoTemplate.findOne(any(Query.class), eq(TransformTaskInstanceDocument.class))).thenReturn(succeededInstance);
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(TransformTaskInstanceDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1, 0L, null));

        TaskInstanceExecuteServiceImpl service = new TaskInstanceExecuteServiceImpl(
                transformTaskRepository, transformTaskLogRepository, apiRepository);
        ReflectionTestUtils.setField(service, "dataSourceFactory", dataSourceFactory);
        ReflectionTestUtils.setField(service, "dataSchemaDefinitionResolver", mock(DataSchemaDefinitionResolver.class));
        ReflectionTestUtils.setField(service, "mongoTemplate", mongoTemplate);
        ReflectionTestUtils.setField(service, "workflowRuntimeProgressService",
                new WorkflowRuntimeProgressService(mongoTemplate, mock(WorkflowMetricsService.class)));

        assertThatThrownBy(() -> service.executeData(new TaskInstanceExecuteDTO()
                .setId(1002L)
                .setRpcType("http")
                .setRequestUrl("https://target.example/project/confirm")
                .setRequestHeaders("{}")
                .setTargetData("{}")))
                .isInstanceOf(ArgumentException.class)
                .hasMessage("任务实例当前状态不允许执行");
        // 状态机拒绝后不得发起目标 RPC，也不得写执行日志
        verifyNoInteractions(dataSourceFactory, transformTaskLogRepository);
    }

    @Test
    void executeDataIncrementsRetryCountAtomicallyAndSkipsFinalRewrite() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("127.0.0.1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        TransformTaskRepository transformTaskRepository = mock(TransformTaskRepository.class);
        TransformTaskLogRepository transformTaskLogRepository = mock(TransformTaskLogRepository.class);
        ApiRepository apiRepository = mock(ApiRepository.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        DataSourceFactory dataSourceFactory = mock(DataSourceFactory.class);
        RpcExecutor rpcExecutor = mock(RpcExecutor.class);
        DataSchemaDefinitionResolver dataSchemaDefinitionResolver = mock(DataSchemaDefinitionResolver.class);

        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument()
                .setTenantId("tenant-1")
                .setTaskId("task-1")
                .setRequestMethod("POST")
                .setRetryCount(0);
        taskInstance.setId(1002L);
        when(mongoTemplate.findOne(any(Query.class), eq(TransformTaskInstanceDocument.class))).thenReturn(taskInstance);
        when(transformTaskRepository.getByTaskId("task-1")).thenReturn(new TransformTask()
                .setTaskId("task-1")
                .setTargetAppId("target-app-id")
                .setTargetAppName("target-app")
                .setTargetModelCode("target-model")
                .setTargetModelName("目标模型"));
        when(apiRepository.getApiByModelCode("target-app-id", "target-model")).thenReturn(new Api()
                .setResponseResultSchema("response-schema"));
        when(dataSourceFactory.getExecutor(RpcTypeEnum.HTTP)).thenReturn(rpcExecutor);
        when(rpcExecutor.exec(eq("target-app"), any(HttpStatement.class), any(Map.class), any(Map.class)))
                .thenReturn(Mono.just("{\"success\":true}"));
        when(dataSchemaDefinitionResolver.resolveResponseModel(eq("response-schema"), any(Map.class)))
                .thenReturn(R.success(Boolean.TRUE));
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(TransformTaskInstanceDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));

        TaskInstanceExecuteServiceImpl service = new TaskInstanceExecuteServiceImpl(
                transformTaskRepository, transformTaskLogRepository, apiRepository);
        ReflectionTestUtils.setField(service, "dataSourceFactory", dataSourceFactory);
        ReflectionTestUtils.setField(service, "dataSchemaDefinitionResolver", dataSchemaDefinitionResolver);
        ReflectionTestUtils.setField(service, "mongoTemplate", mongoTemplate);
        ReflectionTestUtils.setField(service, "workflowRuntimeProgressService",
                new WorkflowRuntimeProgressService(mongoTemplate, mock(WorkflowMetricsService.class)));

        R<Boolean> result = service.executeData(new TaskInstanceExecuteDTO()
                .setId(1002L)
                .setRpcType("http")
                .setRequestUrl("https://target.example/project/confirm")
                .setRequestHeaders("{}")
                .setTargetData("{}"));

        assertThat(result.isSuccess()).isTrue();
        // 对任务实例文档的 updateFirst 恰好两次：入口 CAS 与终态回写
        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate, times(2)).updateFirst(any(Query.class), updateCaptor.capture(), eq(TransformTaskInstanceDocument.class));
        Update casUpdate = updateCaptor.getAllValues().get(0);
        Update finalUpdate = updateCaptor.getAllValues().get(1);
        // CAS：状态置处理中(2) 且 retryCount 原子自增
        assertThat(retryIncOf(casUpdate)).isEqualTo(1);
        assertThat(statusIntOf(casUpdate)).isEqualTo(TaskStatusEnum.HANDING.getCode());
        // 终态回写不再重复写 retryCount
        assertThat(finalUpdate.getUpdateObject().get("$inc")).isNull();
        assertThat(retryIncOf(finalUpdate)).isNull();
        assertThat(statusIntOf(finalUpdate)).isEqualTo(TaskStatusEnum.SUCCESS.getCode());
    }

    private Integer retryIncOf(Update update) {
        Object inc = update.getUpdateObject().get("$inc");
        if (inc instanceof Document document) {
            Object retry = document.get("retryCount");
            return retry instanceof Number ? ((Number) retry).intValue() : null;
        }
        return null;
    }

    private Integer statusIntOf(Update update) {
        Object set = update.getUpdateObject().get("$set");
        if (set instanceof Document document) {
            Object status = document.get("status");
            return status instanceof Number ? ((Number) status).intValue() : null;
        }
        return null;
    }

    private String statusOf(Update update) {
        Object set = update.getUpdateObject().get("$set");
        if (set instanceof Document document) {
            Object status = document.get("status");
            return status instanceof String ? (String) status : null;
        }
        return null;
    }

    private String errorCodeOf(Update update) {
        Object set = update.getUpdateObject().get("$set");
        if (set instanceof Document document) {
            return document.getString("errorCode");
        }
        return null;
    }

    private String errorMessageOf(Update update) {
        Object set = update.getUpdateObject().get("$set");
        if (set instanceof Document document) {
            return document.getString("errorMessage");
        }
        return null;
    }
}
