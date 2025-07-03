package org.apollo.data.gateway.infrastructure.framework.filter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationData;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRequestData;
import org.apollo.data.gateway.infrastructure.framework.enums.DataTransformEnum;
import org.apollo.data.gateway.infrastructure.framework.executor.DataTransformExecutor;
import org.apollo.data.gateway.infrastructure.framework.executor.DataTransformExecutorFactory;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * description: 数据转换任务解析请求过滤器
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Component
public class TransformTaskResolverApiFilter implements ApiFilter, Ordered {

    @Autowired
    private TransformTaskRepository transformTaskRepository;
    @Autowired
    private DataTransformExecutorFactory dataTransformExecutorFactory;

    @Override
    public Object filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        ApplicationAPIData applicationApiData = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA);
        ArgumentAssert.notNull(applicationApiData, "API请求上下文数据不能为空");
        Api api = applicationApiData.getApi();
        ApplicationData applicationData = applicationApiData.getApplicationData();
        List<TransformTask> transformTaskList = transformTaskRepository.list(new LambdaQueryWrapper<TransformTask>()
                .eq(TransformTask::getSourceAppId, applicationData.getAppId())
                .eq(TransformTask::getSourceModelCode, api.getModelCode())
                .eq(TransformTask::getStatus, Boolean.TRUE));
        ArgumentAssert.notNull(transformTaskList, "数据转换任务不存在或已禁用,请联系管理员");

        // 执行请求转换
        List<TaskRequestData> targetRequestDataList = transformTaskList.stream()
                .map(transformTask -> {
                    DataTransformExecutor executor = getExecutor(transformTask);
                    return executor.transformRequest(exchange, applicationApiData, transformTask);
                })
                .collect(Collectors.toList());

        // 将转换后的请求数据放入上下文中
        exchange.getAttributes().put(GatewayConstant.GATEWAY_TARGET_REQUEST_DATA_LIST, targetRequestDataList);
        return chain.filter(exchange);
    }

    /**
     * 根据转换任务获取对应的执行器
     *
     * @param transformTask 转换任务
     * @return 数据转换执行器
     */
    private DataTransformExecutor getExecutor(TransformTask transformTask) {
        String executorCode = transformTask.getRequestTransform()
                ? DataTransformEnum.REQUEST_TRANSFORM.getCode()
                : DataTransformEnum.DEFAULT_NO_TRANSFORM.getCode();
        return dataTransformExecutorFactory.getExecutor(executorCode);
    }

    @Override
    public int getOrder() {
        return Integer.MIN_VALUE + 3;
    }
}
