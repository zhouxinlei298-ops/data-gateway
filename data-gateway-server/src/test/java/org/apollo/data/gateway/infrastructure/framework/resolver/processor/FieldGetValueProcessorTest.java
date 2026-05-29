package org.apollo.data.gateway.infrastructure.framework.resolver.processor;

import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRequest;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.TaskBodyRoleEnum;
import org.junit.jupiter.api.Test;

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
}
