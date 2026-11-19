package org.apollo.data.gateway.infrastructure.framework.resolver.processor;

import cn.hutool.core.convert.Convert;
import cn.hutool.http.HttpStatus;
import com.github.sparkzxl.core.base.HttpCode;
import com.github.sparkzxl.core.base.result.R;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.apollo.data.gateway.infrastructure.framework.entity.ResponseSchemaDefinition;

import java.util.Map;

/**
 * 响应字段处理器接口。
 * <p>
 * 用于在响应解析阶段根据Schema定义中的字段角色（状态码、状态消息、错误码、
 * 错误消息、结果数据）从目标API的响应数据中提取对应字段值，并填充到统一的R结果对象中。
 * <p>
 * 内置处理器实例：
 * <ul>
 *   <li>{@link #STATUS_CODE_PROCESSOR} - 处理状态码字段，判断请求成功/失败</li>
 *   <li>{@link #STATUS_MESSAGE_PROCESSOR} - 处理状态消息字段</li>
 *   <li>{@link #ERROR_CODE_PROCESSOR} - 处理错误码字段，支持匹配值判断成功/失败</li>
 *   <li>{@link #ERROR_MESSAGE_PROCESSOR} - 处理错误消息字段</li>
 *   <li>{@link #RESULT_DATA_PROCESSOR} - 处理结果数据字段</li>
 * </ul>
 *
 * @author zhouxinlei
 * @since 2025-06-22 15:05:14
 */
public interface FieldProcessor {

    /**
     * 状态码字段处理器
     */
    FieldProcessor STATUS_CODE_PROCESSOR = (result, fieldName, responseSchemaDefinition, data) -> {
        Integer statusCode = Convert.toInt(data.get(fieldName));
        if (responseSchemaDefinition.isRequired()) {
            ArgumentAssert.notNull(statusCode, "状态码字段不能为空");
        }
        result.setCode(statusCode);
        if (statusCode == HttpStatus.HTTP_OK) {
            result.setSuccess(true);
            result.setMessage(HttpCode.SUCCESS.getMessage());
        } else {
            result.setMessage(HttpCode.FAILURE.getMessage());
            result.setSuccess(false);
        }
    };
    /**
     * 状态消息字段处理器
     */
    FieldProcessor STATUS_MESSAGE_PROCESSOR = (result, fieldName, responseSchemaDefinition, data) -> {
        String statusMessage = Convert.toStr(data.get(fieldName), null);
        if (responseSchemaDefinition.isRequired()) {
            ArgumentAssert.notEmpty(statusMessage, "状态消息字段不能为空");
        }
        if (StringUtils.isNotEmpty(statusMessage) && StringUtils.isEmpty(result.getMessage())) {
            result.setMessage(statusMessage);
        }
    };
    /**
     * 错误码字段处理器
     */
    FieldProcessor ERROR_CODE_PROCESSOR = (result, fieldName, responseSchemaDefinition, data) -> {
        String errorCode = Convert.toStr(data.get(fieldName), null);
        if (responseSchemaDefinition.isRequired()) {
            ArgumentAssert.notEmpty(errorCode, "错误码字段不能为空");
        }
        if (StringUtils.isNotEmpty(responseSchemaDefinition.getMatchValue())) {
            HttpCode httpCode = Strings.CS.equals(responseSchemaDefinition.getMatchValue(), errorCode) ? HttpCode.SUCCESS : HttpCode.FAILURE;
            result.setCode(httpCode.getCode());
            result.setMessage(httpCode.getMessage());
            result.setSuccess(httpCode.getCode() == HttpStatus.HTTP_OK);
        }
        if (StringUtils.isNotEmpty(errorCode) && StringUtils.isEmpty(result.getErrorCode())) {
            result.setErrorCode(errorCode);
        }
    };
    /**
     * 错误消息字段处理器
     */
    FieldProcessor ERROR_MESSAGE_PROCESSOR = (result, fieldName, responseSchemaDefinition, data) -> {
        String errorMessage = Convert.toStr(data.get(fieldName), null);
        if (responseSchemaDefinition.isRequired()) {
            ArgumentAssert.notEmpty(errorMessage, "错误信息字段不能为空");
        }
        if (StringUtils.isNotEmpty(errorMessage) && StringUtils.isEmpty(result.getErrorMessage())) {
            result.setErrorMessage(errorMessage);
        }
    };
    /**
     * 结果数据字段处理器
     */
    FieldProcessor RESULT_DATA_PROCESSOR = (result, fieldName, responseSchemaDefinition, data) -> {
        Object resultData = data.get(fieldName);
        if (ObjectUtils.isNotEmpty(resultData) && ObjectUtils.isEmpty(result.getResult())) {
            result.setResult(resultData);
        }
    };

    /**
     * 字段处理器
     *
     * @param result                   响应结果
     * @param fieldName                字段名称
     * @param responseSchemaDefinition 响应Schema定义
     * @param data                     响应结果数据
     */
    void process(R<Object> result, String fieldName, ResponseSchemaDefinition responseSchemaDefinition, Map<String, Object> data);
}
