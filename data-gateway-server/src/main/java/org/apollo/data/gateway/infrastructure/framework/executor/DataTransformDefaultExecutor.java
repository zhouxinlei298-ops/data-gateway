package org.apollo.data.gateway.infrastructure.framework.executor;

import cn.hutool.core.net.url.UrlBuilder;
import org.apollo.data.gateway.domain.constant.AppConstant;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiData;
import org.apollo.data.gateway.infrastructure.entity.api.ApiHeader;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationData;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.*;
import org.apollo.data.gateway.infrastructure.framework.enums.DataTransformEnum;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * description: 请求数据转换执行器
 *
 * @author zhouxinlei
 * @since 2025-06-12 15:54:53
 */
@Component
public class DataTransformDefaultExecutor implements DataTransformExecutor {

    @Autowired
    private ApplicationRepository applicationRepository;
    @Autowired
    private ApiRepository apiRepository;

    @Override
    public TaskRequestData transformRequest(ServerApiDataExchange exchange, ApplicationAPIData applicationApiData, TransformTask transformTask) {
        RequestData requestData = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA);
        TaskRequestData taskRequestData = new TaskRequestData();
        taskRequestData.setTransformTask(transformTask);
        String targetAppId = transformTask.getTargetAppId();
        String targetModelCode = transformTask.getTargetModelCode();
        ApplicationData targetApplicationData = applicationRepository.getByAppId(targetAppId);
        ApiData targetApiData = apiRepository.getApiDataByModelCode(targetAppId, targetModelCode);
        taskRequestData.setApiData(targetApiData);
        String apiUrl = UrlBuilder.of(targetApplicationData.getEndpoint()).addPath(targetApiData.getApiPath()).build();
        taskRequestData.setUrl(apiUrl);
        taskRequestData.setMethod(HttpMethod.resolve(targetApiData.getRequestMethod()));
        taskRequestData.addHeader(AppConstant.APP_ID, targetAppId);
        List<ApiHeader> apiHeaderList = targetApiData.getHeaders();
        for (ApiHeader apiHeader : apiHeaderList) {
            taskRequestData.addHeader(apiHeader.getHeaderName(), apiHeader.getHeaderValue());
        }
        // 原始请求参数body
        SchemaFieldTypeEnum bodyType = requestData.getBody().getBodyType();
        RequestBodyData originalBody = new RequestBodyData();
        originalBody.setBody(exchange.getRequestDataParam().getParam());
        originalBody.setBodyType(bodyType);
        taskRequestData.setOriginalBody(originalBody);

        // 原始请求参数body
        RequestBodyData originalDecryptBody = new RequestBodyData();
        originalDecryptBody.setBodyType(bodyType);
        originalDecryptBody.setBody(requestData.getBody().getBody());
        taskRequestData.setOriginalDecryptBody(originalDecryptBody);

        // 转化后body
        RequestBodyData targetBody = new RequestBodyData();
        targetBody.setBodyType(bodyType);
        targetBody.setBody(requestData.getBody().getBody());
        taskRequestData.setBody(targetBody);

        // 转化后加密body
        RequestBodyData encryptBody = new RequestBodyData();
        encryptBody.setBodyType(bodyType);
        encryptBody.setBody(requestData.getBody().getBody());
        taskRequestData.setEncryptBody(encryptBody);

        return taskRequestData;
    }

    @Override
    public Object transformResponse(ServerApiDataExchange exchange, TaskResponseData taskResponseData, List<ApiResponseField> responseSchemaFields) {
        return taskResponseData.getData();
    }

    @Override
    public String named() {
        return DataTransformEnum.DEFAULT_NO_TRANSFORM.getCode();
    }
}
