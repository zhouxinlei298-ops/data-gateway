package org.apollo.data.gateway.infrastructure.framework.resolver.processor;

import org.apollo.data.gateway.infrastructure.entity.application.EnvironmentVariable;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRpcRequest;
import org.apollo.data.gateway.infrastructure.framework.resolver.RequestBodyDataResolver;

import java.util.Map;

/**
 * 字段值获取处理器接口。
 * <p>
 * 根据字段名称从不同数据源中获取对应的字段值。每个处理器绑定一个泛型数据源类型，
 * 用于在请求结构构建阶段从环境变量、转换任务上下文或请求参数中提取字段值。
 * <p>
 * 内置处理器实例：
 * <ul>
 *   <li>{@link #ENVIRONMENT_VARIABLE_PROCESSOR} - 从环境变量Map中获取字段值</li>
 *   <li>{@link #TRANSFORM_TASK_VALUE_PROCESSOR} - 从转换任务请求中获取有效的请求体</li>
 *   <li>{@link #REQUEST_PARAM_VALUE_PROCESSOR} - 从请求参数Map中获取字段值</li>
 * </ul>
 *
 * @param <T> 数据源类型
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
     * <p>
     * 当前 datasource=transform_task 表示取 TaskRequest 的最终请求体整体：
     * 优先 RE_ENCRYPT，否则 BODY。fieldName 仅用于 schema 字段定位，
     * 不用于从 body 中取子字段。
     */
    FieldGetValueProcessor<TaskRpcRequest> TRANSFORM_TASK_VALUE_PROCESSOR = (fieldName, data) -> {
        if (data == null) {
            return null;
        }
        RequestBodyData effectiveBody = data.getEffectiveBody();
        return RequestBodyDataResolver.convertBodyToString(effectiveBody);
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
