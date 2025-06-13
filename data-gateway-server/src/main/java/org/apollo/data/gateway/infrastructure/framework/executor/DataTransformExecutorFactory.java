package org.apollo.data.gateway.infrastructure.framework.executor;

import com.google.common.collect.Maps;
import org.apache.commons.collections4.CollectionUtils;
import org.phoenix.core.support.ArgumentAssert;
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

}
