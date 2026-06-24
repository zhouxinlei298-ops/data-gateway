package org.apollo.data.gateway.infrastructure.framework.workflow;

import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingPlanCompiler;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingPlanExecutor;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.apollo.gateway.common.entity.ApiData;
import org.apollo.gateway.common.entity.ApplicationData;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class WorkflowTaskNodeTaskInstanceBuilderTest {

    @Test
    void buildsPlainTransformTaskInstanceFromWorkflowContextData() {
        TransformTaskRepository transformTaskRepository = mock(TransformTaskRepository.class);
        ApplicationRepository applicationRepository = mock(ApplicationRepository.class);
        ApiRepository apiRepository = mock(ApiRepository.class);
        FieldMappingRepository fieldMappingRepository = mock(FieldMappingRepository.class);
        MappingPlanCompiler mappingPlanCompiler = mock(MappingPlanCompiler.class);
        MappingPlanExecutor mappingPlanExecutor = mock(MappingPlanExecutor.class);
        DataSchemaDefinitionResolver dataSchemaDefinitionResolver = mock(DataSchemaDefinitionResolver.class);
        WorkflowNodeTaskInstanceBuilder builder = new WorkflowNodeTaskInstanceBuilder(
                transformTaskRepository,
                applicationRepository,
                apiRepository,
                fieldMappingRepository,
                mappingPlanCompiler,
                mappingPlanExecutor,
                dataSchemaDefinitionResolver);

        TransformTask transformTask = new TransformTask()
                .setTenantId("tenant-1")
                .setTaskId("task-next")
                .setTaskName("next task")
                .setTargetAppId("target-app")
                .setTargetAppName("Target App")
                .setTargetModelCode("target-model")
                .setTargetModelName("Target Model")
                .setRequestTransform(false)
                .setMaxRetries(3);
        ApplicationData applicationData = new ApplicationData()
                .setAppId("target-app")
                .setEndpoint("https://target.example");
        ApiData apiData = new ApiData()
                .setAppId("target-app")
                .setModelCode("target-model")
                .setApiPath("/sync")
                .setRpcType("http")
                .setRequestMethod("POST")
                .setRequestFormat("JSON")
                .setResponseStructureDefinition("");
        when(transformTaskRepository.getByTaskId("task-next")).thenReturn(transformTask);
        when(applicationRepository.getApplicationDataByAppId("target-app")).thenReturn(applicationData);
        when(apiRepository.getApiDataByModelCode("target-app", "target-model")).thenReturn(apiData);

        WorkflowInstanceDocument workflowInstance = new WorkflowInstanceDocument()
                .setContextData(Map.of("projectCode", "P001"));
        WorkflowNodeInstanceDocument nodeInstance = new WorkflowNodeInstanceDocument()
                .setTenantId("tenant-1")
                .setTaskId("task-next");

        TransformTaskInstanceDocument instance = builder.build(workflowInstance, nodeInstance);

        assertThat(instance.getTaskId()).isEqualTo("task-next");
        assertThat(instance.getRequestUrl()).isEqualTo("https://target.example/sync");
        assertThat(instance.getSourceData()).contains("\"projectCode\":\"P001\"");
        assertThat(instance.getSourceDecryptData()).contains("\"projectCode\":\"P001\"");
        assertThat(instance.getTargetData()).contains("\"projectCode\":\"P001\"");
        assertThat(instance.getStatus()).isEqualTo(TaskStatusEnum.IN_HAND.getCode());
        assertThat(instance.getTargetModelCode()).isEqualTo("target-model");
        assertThat(hasField(TransformTaskInstanceDocument.class, "workflowInstanceId")).isFalse();
        assertThat(hasField(TransformTaskInstanceDocument.class, "workflowNodeKey")).isFalse();
    }

    private boolean hasField(Class<?> type, String fieldName) {
        for (Field field : type.getDeclaredFields()) {
            if (fieldName.equals(field.getName())) {
                return true;
            }
        }
        return false;
    }
}
