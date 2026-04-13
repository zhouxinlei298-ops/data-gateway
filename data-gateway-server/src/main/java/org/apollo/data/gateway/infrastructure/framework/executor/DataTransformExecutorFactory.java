package org.apollo.data.gateway.infrastructure.framework.executor;

import com.google.common.collect.Maps;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.enums.DataTransformEnum;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * description: 数据转换执行器工厂
 *
 * @author zhouxinlei
 * @since 2025-06-12 16:02:01
 */
@Component
public class DataTransformExecutorFactory {

    private final Map<String, DataTransformExecutor> workflowActionHandlerMap = Maps.newHashMap();

    public DataTransformExecutorFactory(final List<DataTransformExecutor> workflowActionHandlers) {
        if (CollectionUtils.isNotEmpty(workflowActionHandlers)) {
            workflowActionHandlers.forEach(workflowActionHandler -> {
                workflowActionHandlerMap.put(workflowActionHandler.named(), workflowActionHandler);
            });
        }
    }

    public DataTransformExecutor getExecutor(String type) {
        DataTransformExecutor workflowActionHandler = workflowActionHandlerMap.get(type);
        ArgumentAssert.notNull(workflowActionHandler, "未知数据转换执行器");
        return workflowActionHandler;
    }

    /**
     * 根据转换任务获取对应的执行器
     *
     * @param transformTask 转换任务
     * @return 数据转换执行器
     */
    public DataTransformExecutor getExecutor(TransformTask transformTask) {
        String executorCode = transformTask.getRequestTransform()
                ? DataTransformEnum.REQUEST_TRANSFORM.getCode()
                : DataTransformEnum.DEFAULT_NO_TRANSFORM.getCode();
        return getExecutor(executorCode);
    }

    /**
     * 根据转换任务获取对应的执行器
     *
     * @param transform 转换判断
     * @return 数据转换执行器
     */
    public DataTransformExecutor getExecutor(Boolean transform) {
        String executorCode = ObjectUtils.isNotEmpty(transform) && transform
                ? DataTransformEnum.REQUEST_TRANSFORM.getCode()
                : DataTransformEnum.DEFAULT_NO_TRANSFORM.getCode();
        return getExecutor(executorCode);
    }

}
