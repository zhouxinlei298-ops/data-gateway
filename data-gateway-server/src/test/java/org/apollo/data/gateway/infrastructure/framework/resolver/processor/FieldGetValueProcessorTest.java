package org.apollo.data.gateway.infrastructure.framework.resolver.processor;

import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRequest;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.TaskBodyRoleEnum;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class FieldGetValueProcessorTest {

    @Test
    void transformTaskValueProcessorSerializesStructuredBody() {
        TaskRequest request = new TaskRequest();
        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBodyType(SchemaFieldTypeEnum.JSON);
        bodyData.setBody(Map.of("id", "u-1"));
        request.setBody(TaskBodyRoleEnum.BODY, bodyData);

        Object result = FieldGetValueProcessor.TRANSFORM_TASK_VALUE_PROCESSOR.process("body", request);

        assertThat(result).isEqualTo("{\"id\":\"u-1\"}");
    }

    @Test
    void transformTaskValueProcessorAllowsMissingBody() {
        TaskRequest request = new TaskRequest();

        Object result = FieldGetValueProcessor.TRANSFORM_TASK_VALUE_PROCESSOR.process("body", request);

        assertThat(result).isNull();
    }

    @Test
    void transformTaskValueProcessorTreatsFieldNameAsSchemaTargetOnly() {
        TaskRequest request = new TaskRequest();
        request.setBody(TaskBodyRoleEnum.BODY, body(SchemaFieldTypeEnum.JSON, Map.of("id", "u-1")));

        Object result = FieldGetValueProcessor.TRANSFORM_TASK_VALUE_PROCESSOR.process("anySchemaField", request);

        assertThat(result).isEqualTo("{\"id\":\"u-1\"}");
    }

    @Test
    void taskRequestKeepsBodyRoleAndInheritedBodyInSync() {
        TaskRequest request = new TaskRequest();
        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBodyType(SchemaFieldTypeEnum.JSON);
        bodyData.setBody(Map.of("id", "u-1"));

        request.setBody(TaskBodyRoleEnum.BODY, bodyData);

        assertThat(request.getBody()).isSameAs(bodyData);
        assertThat(ReflectionTestUtils.getField(request, "body")).isSameAs(bodyData);
    }

    @Test
    void transformTaskValueProcessorUsesReEncryptBodyWhenPresent() {
        TaskRequest request = new TaskRequest();
        request.setBody(TaskBodyRoleEnum.BODY, body(SchemaFieldTypeEnum.JSON, Map.of("id", "u-1")));
        request.setBody(TaskBodyRoleEnum.RE_ENCRYPT, body(SchemaFieldTypeEnum.STRING, "cipher-text"));

        Object result = FieldGetValueProcessor.TRANSFORM_TASK_VALUE_PROCESSOR.process("body", request);

        assertThat(result).isEqualTo("cipher-text");
    }

    private static RequestBodyData body(SchemaFieldTypeEnum bodyType, Object body) {
        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBodyType(bodyType);
        bodyData.setBody(body);
        return bodyData;
    }
}
