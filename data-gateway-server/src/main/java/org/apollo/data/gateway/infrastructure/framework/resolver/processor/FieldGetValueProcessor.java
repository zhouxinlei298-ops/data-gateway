package org.apollo.data.gateway.infrastructure.framework.resolver.processor;

import org.apollo.data.gateway.infrastructure.entity.application.EnvironmentVariable;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRequest;
import org.apollo.data.gateway.infrastructure.framework.enums.TaskBodyRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.RequestBodyDataResolver;

import java.util.Map;

/**
 * description: 字段获取处理器
 *
 * @author zhouxinlei
 * @since 2025-06-22 15:05:14
 */
public interface FieldGetValueProcessor<T> {

    /**
     * 字段值获取处理器
     *
     * @param fieldName 字段名称
     * @param data      数据对象
     */
    Object process(String fieldName, T data);


    /**
     * 环境变量字段获取处理器
     */
    FieldGetValueProcessor<Map<String, EnvironmentVariable>> ENVIRONMENT_VARIABLE_PROCESSOR = (fieldName, data) -> {
        // 使用泛型类型约束确保类型安全
        if (data != null) {
            EnvironmentVariable environmentVariable = data.get(fieldName);
            return environmentVariable != null ? environmentVariable.getVariableValue() : null;
        }
        return null;
    };

    /**
     * 转换任务字段获取处理器
     */
    FieldGetValueProcessor<TaskRequest> TRANSFORM_TASK_VALUE_PROCESSOR = (fieldName, data) -> {
        if (data == null) {
            return null;
        }
        RequestBodyData reEncryptBody = data.getBody(TaskBodyRoleEnum.RE_ENCRYPT);
        RequestBodyData finalBody = reEncryptBody != null && reEncryptBody.getBody() != null
                ? reEncryptBody
                : data.getBody();
        return RequestBodyDataResolver.convertBodyToString(finalBody);
    };

    /**
     * 请求参数获取处理器
     */
    FieldGetValueProcessor<Map<String, Object>> REQUEST_PARAM_VALUE_PROCESSOR = (fieldName, dataMap) -> {
        Object value = dataMap.get(fieldName);
        if (value == null) {
            return null;
        }
        // 根据需要进行类型转换
        if (value instanceof String) {
            return value;
        }
        return value.toString();
    };

}
