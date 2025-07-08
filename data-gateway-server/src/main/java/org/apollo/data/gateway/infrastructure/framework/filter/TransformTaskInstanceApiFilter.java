package org.apollo.data.gateway.infrastructure.framework.filter;

import cn.hutool.core.convert.Convert;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.domain.model.dto.openapi.OpenApiDataSignFinalRequest;
import org.apollo.data.gateway.domain.model.dto.openapi.OpenApiDataSignRequest;
import org.apollo.data.gateway.domain.repository.task.TransformTaskInstanceRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiData;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskInstance;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRequestData;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * description: 数据转换任务实例保存请求过滤器
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Slf4j
@Component
public class TransformTaskInstanceApiFilter implements ApiFilter, Ordered {

    @Autowired
    private TransformTaskInstanceRepository transformTaskInstanceRepository;
    @Autowired
    private DataSchemaDefinitionResolver dataSchemaDefinitionResolver;

    @Override
    public Object filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        List<TaskRequestData> targetRequestDataList = exchange.getAttribute(GatewayConstant.GATEWAY_TARGET_REQUEST_DATA_LIST);
        ArgumentAssert.notEmpty(targetRequestDataList, "数据转换任务不能为空");

        List<TransformTaskInstance> transformTaskInstanceList = targetRequestDataList.stream()
                .map(targetRequestData -> buildTransformTaskInstance(exchange, targetRequestData))
                .collect(Collectors.toList());

        transformTaskInstanceRepository.saveBatch(transformTaskInstanceList);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_TRANSFORM_TASK_INSTANCE_LIST, transformTaskInstanceList);

        return chain.filter(exchange);
    }

    /**
     * 构建数据转换任务实例
     *
     * @param exchange          exchange
     * @param targetRequestData 目标请求数据
     * @return TransformTaskInstance
     */
    private TransformTaskInstance buildTransformTaskInstance(ServerApiDataExchange exchange, TaskRequestData targetRequestData) {
        TransformTaskInstance transformTaskInstance = new TransformTaskInstance();
        TransformTask transformTask = targetRequestData.getTransformTask();
        ApiData targetApiData = targetRequestData.getTargetApiData();

        // 设置基本信息
        transformTaskInstance.setTenantId(transformTask.getTenantId());
        transformTaskInstance.setTaskId(transformTask.getTaskId());
        transformTaskInstance.setTaskName(transformTask.getTaskName());
        transformTaskInstance.setRpcType(targetApiData.getRpcType());
        transformTaskInstance.setRequestUrl(targetRequestData.getUrl());
        transformTaskInstance.setRequestFormat(targetApiData.getRequestFormat());
        transformTaskInstance.setRequestMethod(targetApiData.getRequestMethod());
        transformTaskInstance.setSourceModelCode(transformTask.getSourceModelCode());
        transformTaskInstance.setSourceModelName(transformTask.getSourceModelName());
        transformTaskInstance.setTargetModelCode(transformTask.getTargetModelCode());
        transformTaskInstance.setTargetModelName(transformTask.getTargetModelName());
        transformTaskInstance.setRetryCount(0);
        transformTaskInstance.setMaxRetries(transformTask.getMaxRetries());

        // 设置请求头
        if (MapUtils.isNotEmpty(targetRequestData.getHeaders())) {
            transformTaskInstance.setRequestHeaders(JsonUtils.getJson().toJson(targetRequestData.getHeaders()));
        }

        // 设置响应模式定义
        String targetResponseStructureDefinition = targetApiData.getResponseStructureDefinition();
        ArgumentAssert.notEmpty(targetResponseStructureDefinition, "响应结构定义未设置");
        transformTaskInstance.setTargetResponseStructureDefinition(targetResponseStructureDefinition);

        // 设置源数据
        RequestDataParam requestDataParam = exchange.getRequestDataParam();
        transformTaskInstance.setSourceData(JsonUtils.getJson().toJson(requestDataParam));

        // 设置源解密数据
        RequestBodyData originalDecryptBody = targetRequestData.getOriginalDecryptBody();
        transformTaskInstance.setSourceDecryptData(convertBodyToString(originalDecryptBody));

        // 设置目标解密数据
        RequestBodyData body = targetRequestData.getBody();
        transformTaskInstance.setTargetDecryptData(convertBodyToString(body));

        // 解析请求Body数据至请求结构
        String requestStructureDefinition = targetApiData.getRequestStructureDefinition();
        ArgumentAssert.notEmpty(requestStructureDefinition, "API接口【{}】请求结构定义不能为空", targetApiData.getApiName());
        Object requestStructureData = dataSchemaDefinitionResolver.resolver2RequestStructureData(requestStructureDefinition, requestDataParam, targetRequestData);
        transformTaskInstance.setTargetData(JsonUtils.getJson().toJson(requestStructureData));

        // 设置状态
        transformTaskInstance.setStatus(1);

        return transformTaskInstance;
    }

    /**
     * 转换body数据为字符串
     *
     * @param bodyData 请求Body数据
     * @return String
     */
    private String convertBodyToString(RequestBodyData bodyData) {
        Object body = bodyData.getBody();
        if (body instanceof String || bodyData.getBodyType().equals(SchemaFieldTypeEnum.STRING)) {
            return Convert.toStr(body);
        }
        return JsonUtils.getJson().toJson(body);
    }

    /**
     * 构建请求参数
     *
     * @param requestDataParam  请求数据参数实体类
     * @param targetRequestData 目标请求数据
     * @return OpenApiDataSignRequest
     */
    private OpenApiDataSignFinalRequest buildDataSignFinalRequest(RequestDataParam requestDataParam, TaskRequestData targetRequestData) {
        OpenApiDataSignFinalRequest dataSignRequest = new OpenApiDataSignFinalRequest();
        dataSignRequest.setNonce(requestDataParam.getNonce());
        dataSignRequest.setTimestamp(requestDataParam.getTimestamp());
        dataSignRequest.setSign(requestDataParam.getSign());
        RequestBodyData finalBody = ObjectUtils.isNotEmpty(targetRequestData.getEncryptBody())
                ? targetRequestData.getEncryptBody()
                : targetRequestData.getBody();

        OpenApiDataSignFinalRequest.BodyData body = new OpenApiDataSignFinalRequest.BodyData();
        body.setParam(convertBodyToString(finalBody));
        body.setCode(requestDataParam.getCode());
        dataSignRequest.setBody(body);
        dataSignRequest.setSignType("SM4");
        dataSignRequest.setCstNo("XEJGPT");
        dataSignRequest.setVersion("1.0");
        dataSignRequest.setPlatNo("XEUP100000003");
        return dataSignRequest;
    }

    /**
     * 构建请求参数
     *
     * @param requestDataParam  请求数据参数实体类
     * @param targetRequestData 目标请求数据
     * @return OpenApiDataSignRequest
     */
    private OpenApiDataSignRequest buildDataSignRequest(RequestDataParam requestDataParam, TaskRequestData targetRequestData) {
        OpenApiDataSignRequest dataSignRequest = new OpenApiDataSignRequest();
        dataSignRequest.setNonce(requestDataParam.getNonce());
        dataSignRequest.setTimestamp(requestDataParam.getTimestamp());
        dataSignRequest.setCode(requestDataParam.getCode());

        RequestBodyData finalBody = ObjectUtils.isNotEmpty(targetRequestData.getEncryptBody())
                ? targetRequestData.getEncryptBody()
                : targetRequestData.getBody();

        dataSignRequest.setParam(convertBodyToString(finalBody));
        return dataSignRequest;
    }

    @Override
    public int getOrder() {
        return Integer.MIN_VALUE + 4;
    }
}
