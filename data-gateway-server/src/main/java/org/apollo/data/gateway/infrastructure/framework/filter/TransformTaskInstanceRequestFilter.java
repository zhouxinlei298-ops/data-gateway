package org.apollo.data.gateway.infrastructure.framework.filter;

import cn.hutool.core.convert.Convert;
import com.google.common.collect.Lists;
import org.apache.commons.collections4.MapUtils;
import org.apollo.data.gateway.domain.constant.enums.FieldTypeEnum;
import org.apollo.data.gateway.domain.model.dto.openapi.OpenApiDataSignRequest;
import org.apollo.data.gateway.domain.repository.task.TransformTaskInstanceRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiData;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseSchema;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskInstance;
import org.apollo.data.gateway.infrastructure.framework.chain.RequestFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRequestData;
import org.apollo.data.gateway.infrastructure.framework.web.ServerWebDataExchange;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * description: 数据转换任务实例保存请求过滤器
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Component
public class TransformTaskInstanceRequestFilter implements RequestFilter, Ordered {

    @Autowired
    private TransformTaskInstanceRepository transformTaskInstanceRepository;

    @Override
    public Object filter(ServerWebDataExchange exchange, RequestFilterChain chain) {
        List<TaskRequestData> targetRequestDataList = exchange.getAttribute(GatewayConstant.GATEWAY_TARGET_REQUEST_DATA_LIST);
        ArgumentAssert.notEmpty(targetRequestDataList, "数据转换任务不能为空");
        List<TransformTaskInstance> transformTaskInstanceList = Lists.newArrayList();
        for (TaskRequestData targetRequestData : Objects.requireNonNull(targetRequestDataList)) {
            TransformTaskInstance transformTaskInstance = new TransformTaskInstance();
            TransformTask transformTask = targetRequestData.getTransformTask();
            transformTaskInstance.setTenantId(transformTask.getTenantId());
            transformTaskInstance.setTaskId(transformTask.getTaskId());
            ApiData targetApiData = targetRequestData.getApiData();
            String rpcType = targetApiData.getRpcType();
            transformTaskInstance.setRpcType(rpcType);
            transformTaskInstance.setRequestUrl(targetRequestData.getUrl());
            transformTaskInstance.setRequestFormat(targetApiData.getRequestFormat());
            transformTaskInstance.setRequestMethod(targetApiData.getRequestMethod());
            transformTaskInstance.setSourceModelCode(transformTask.getSourceModelCode());
            transformTaskInstance.setSourceModelName(transformTask.getSourceModelName());
            transformTaskInstance.setTargetModelCode(transformTask.getTargetModelCode());
            transformTaskInstance.setTargetModelName(transformTask.getTargetModelName());
            if (MapUtils.isNotEmpty(targetRequestData.getHeaders())) {
                transformTaskInstance.setRequestHeaders(JsonUtils.getJson().toJson(targetRequestData.getHeaders()));
            }
            ApiResponseSchema targetResponseSchema = targetApiData.getResponseSchema();
            ArgumentAssert.notNull(targetResponseSchema,"响应信息模型未设置");
            if (targetResponseSchema != null) {
                transformTaskInstance.setTargetResponseSchemaDefinition(targetResponseSchema.getSchemaDefinition());
            }
            RequestDataParam requestDataParam = exchange.getRequestDataParam();
            transformTaskInstance.setSourceData(JsonUtils.getJson().toJson(requestDataParam));
            RequestBodyData originalDecryptBody = targetRequestData.getOriginalDecryptBody();
            if (originalDecryptBody.getBody() instanceof String || originalDecryptBody.getBodyType().equals(FieldTypeEnum.STRING)) {
                transformTaskInstance.setSourceDecryptData(Convert.toStr(originalDecryptBody.getBody()));
            } else {
                transformTaskInstance.setSourceDecryptData(JsonUtils.getJson().toJson(originalDecryptBody.getBody()));
            }
            RequestBodyData body = targetRequestData.getBody();
            if (body.getBody() instanceof String || body.getBodyType().equals(FieldTypeEnum.STRING)) {
                transformTaskInstance.setTargetDecryptData(Convert.toStr(body.getBody()));
            } else {
                transformTaskInstance.setTargetDecryptData(JsonUtils.getJson().toJson(body.getBody()));
            }
            OpenApiDataSignRequest openApiDataSignRequest = new OpenApiDataSignRequest();
            openApiDataSignRequest.setNonce(requestDataParam.getNonce());
            openApiDataSignRequest.setTimestamp(requestDataParam.getTimestamp());
            openApiDataSignRequest.setCode(requestDataParam.getCode());
            RequestBodyData encryptBody = targetRequestData.getEncryptBody();
            if (encryptBody.getBody() instanceof String || originalDecryptBody.getBodyType().equals(FieldTypeEnum.STRING)) {
                String bodyParam = Convert.toStr(encryptBody.getBody());
                openApiDataSignRequest.setParam(bodyParam);
            } else {
                String jsonParam = JsonUtils.getJson().toJson(encryptBody.getBody());
                openApiDataSignRequest.setParam(jsonParam);
            }
            transformTaskInstance.setTargetData(JsonUtils.getJson().toJson(openApiDataSignRequest));
            transformTaskInstance.setStatus(1);
            transformTaskInstanceList.add(transformTaskInstance);
        }
        transformTaskInstanceRepository.saveBatch(transformTaskInstanceList);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_TRANSFORM_TASK_INSTANCE_LIST, transformTaskInstanceList);
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return Integer.MIN_VALUE + 4;
    }
}
