package org.apollo.data.gateway.infrastructure.framework.filter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.google.common.collect.Lists;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRequestData;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationData;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.chain.RequestFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.enums.DataTransformEnum;
import org.apollo.data.gateway.infrastructure.framework.executor.DataTransformExecutor;
import org.apollo.data.gateway.infrastructure.framework.executor.DataTransformExecutorFactory;
import org.apollo.data.gateway.infrastructure.framework.web.ServerWebDataExchange;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * description: 应用请求过滤器
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Component
public class TransformTaskRequestFilter implements RequestFilter, Ordered {

    @Autowired
    private TransformTaskRepository transformTaskRepository;
    @Autowired
    private DataTransformExecutorFactory dataTransformExecutorFactory;

    @Override
    public Object filter(ServerWebDataExchange exchange, RequestFilterChain chain) {
        ApplicationAPIData applicationApiData = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA);
        Api api = applicationApiData.getApi();
        ApplicationData applicationData = applicationApiData.getApplicationData();
        List<TransformTask> transformTaskList = transformTaskRepository.list(new LambdaQueryWrapper<TransformTask>()
                .eq(TransformTask::getSourceAppId, applicationData.getAppId())
                .eq(TransformTask::getSourceModelCode, api.getModelCode()));
        ArgumentAssert.notNull(transformTaskList, "数据转换任务不存在,请联系管理员");
        List<TaskRequestData> targetRequestDataList = Lists.newArrayList();
        for (TransformTask transformTask : transformTaskList) {
            TaskRequestData taskRequestData;
            if (transformTask.getRequestTransform()) {
                DataTransformExecutor dataTransformExecutor = dataTransformExecutorFactory.getExecutor(DataTransformEnum.REQUEST_TRANSFORM.getCode());
                taskRequestData = dataTransformExecutor.transform(exchange, applicationApiData, transformTask);
            } else if (transformTask.getResponseTransform()) {
                DataTransformExecutor dataTransformExecutor = dataTransformExecutorFactory.getExecutor(DataTransformEnum.REQUEST_TRANSFORM.getCode());
                taskRequestData = dataTransformExecutor.transform(exchange, applicationApiData, transformTask);
            } else {
                DataTransformExecutor dataTransformExecutor = dataTransformExecutorFactory.getExecutor(DataTransformEnum.REQUEST_TRANSFORM.getCode());
                taskRequestData = dataTransformExecutor.transform(exchange, applicationApiData, transformTask);
            }
            targetRequestDataList.add(taskRequestData);
        }
        exchange.getAttributes().put(GatewayConstant.GATEWAY_TARGET_REQUEST_DATA_LIST, targetRequestDataList);
        //return chain.filter(exchange);
        return targetRequestDataList;
    }

    @Override
    public int getOrder() {
        return Integer.MIN_VALUE + 3;
    }
}
