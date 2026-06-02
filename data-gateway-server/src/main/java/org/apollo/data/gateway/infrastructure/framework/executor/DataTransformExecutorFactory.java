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

    private final Map<DataTransformEnum, DataTransformExecutor> executorMap = Maps.newHashMap();

    public DataTransformExecutorFactory(final List<DataTransformExecutor> executors) {
        if (CollectionUtils.isNotEmpty(executors)) {
            executors.forEach(executor -> executorMap.put(executor.type(), executor));
        }
    }

    public DataTransformExecutor getExecutor(DataTransformEnum type) {
        DataTransformExecutor executor = executorMap.get(type);
        ArgumentAssert.notNull(executor, "未知数据转换执行器: " + ObjectUtils.defaultIfNull(type, "null"));
        return executor;
    }

    /**
     * 根据转换任务获取请求方向的执行器
     *
     * @param transformTask 转换任务
     * @return 数据转换执行器
     */
    public DataTransformExecutor getRequestExecutor(TransformTask transformTask) {
        return getExecutor(resolveType(transformTask.getRequestTransform()));
    }

    /**
     * 根据转换任务获取响应方向的执行器
     *
     * @param transformTask 转换任务
     * @return 数据转换执行器
     */
    public DataTransformExecutor getResponseExecutor(TransformTask transformTask) {
        return getExecutor(resolveType(transformTask.getResponseTransform()));
    }

    /**
     * 根据布尔标志解析执行器类型
     * 新增策略类型时，只需修改此方法和添加对应的 Executor 实现
     *
     * @param transform 是否需要转换
     * @return 执行器类型标识
     */
    private DataTransformEnum resolveType(Boolean transform) {
        return Boolean.TRUE.equals(transform)
                ? DataTransformEnum.FIELD_MAPPING
                : DataTransformEnum.PASS_THROUGH;
    }

}
