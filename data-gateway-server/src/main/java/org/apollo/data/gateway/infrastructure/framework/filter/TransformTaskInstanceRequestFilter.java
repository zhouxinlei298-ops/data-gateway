package org.apollo.data.gateway.infrastructure.framework.filter;

import com.google.common.collect.Lists;
import org.apache.commons.collections4.MapUtils;
import org.apollo.data.gateway.domain.constant.enums.FieldTypeEnum;
import org.apollo.data.gateway.domain.repository.task.TransformTaskInstanceRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiData;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskInstance;
import org.apollo.data.gateway.infrastructure.framework.chain.RequestFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRequestData;
import org.apollo.data.gateway.infrastructure.framework.web.ServerWebDataExchange;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * description: 目标请求body映射请求过滤器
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
        for (TaskRequestData taskRequestData : targetRequestDataList) {
            TransformTaskInstance transformTaskInstance = new TransformTaskInstance();
            TransformTask transformTask = taskRequestData.getTransformTask();
            transformTaskInstance.setTaskId(transformTask.getTaskId());
            ApiData apiData = taskRequestData.getApiData();
            String rpcType = apiData.getRpcType();
            transformTaskInstance.setProtocol(rpcType);
            transformTaskInstance.setRequestUrl(taskRequestData.getUrl());
            transformTaskInstance.setRequestFormat(apiData.getRequestFormat());
            transformTaskInstance.setRequestMethod(apiData.getRequestMethod());
            if (MapUtils.isNotEmpty(taskRequestData.getHeaders())) {
                transformTaskInstance.setRequestHeaders(JsonUtils.getJson().toJson(taskRequestData.getHeaders()));
            }
            RequestBodyData originalBody = taskRequestData.getOriginalBody();
            if (originalBody.getBodyType().equals(FieldTypeEnum.STRING)) {
                transformTaskInstance.setSourceData((String) originalBody.getBody());
            } else {
                transformTaskInstance.setSourceData(JsonUtils.getJson().toJson(originalBody.getBody()));
            }
            RequestBodyData originalDecryptBody = taskRequestData.getOriginalDecryptBody();
            if (originalDecryptBody.getBodyType().equals(FieldTypeEnum.STRING)) {
                transformTaskInstance.setSourceDecryptData((String) originalDecryptBody.getBody());
            } else {
                transformTaskInstance.setSourceDecryptData(JsonUtils.getJson().toJson(originalDecryptBody.getBody()));
            }
            RequestBodyData body = taskRequestData.getBody();
            if (body.getBodyType().equals(FieldTypeEnum.STRING)) {
                transformTaskInstance.setTargetDecryptData((String) body.getBody());
            } else {
                transformTaskInstance.setTargetDecryptData(JsonUtils.getJson().toJson(body.getBody()));
            }
            RequestBodyData encryptBody = taskRequestData.getEncryptBody();
            Object encryptBodyBody = encryptBody.getBody();
            if (encryptBody.getBodyType().equals(FieldTypeEnum.STRING)) {
                transformTaskInstance.setTargetData((String) encryptBodyBody);
            } else {
                transformTaskInstance.setTargetData(JsonUtils.getJson().toJson(encryptBodyBody));
            }
            transformTaskInstance.setRetryedCount(0);
            transformTaskInstance.setStatus(1);
            transformTaskInstanceList.add(transformTaskInstance);
        }
        System.out.println(JsonUtils.getJson().toJsonPretty(transformTaskInstanceList));
        return targetRequestDataList;
    }

    @Override
    public int getOrder() {
        return Integer.MIN_VALUE + 4;
    }
}
