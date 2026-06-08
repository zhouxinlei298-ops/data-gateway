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
 * 数据转换执行器工厂，根据转换类型（DataTransformEnum）查找对应的执行器实现。
 * <p>
 * 通过Spring自动注入所有 {@link DataTransformExecutor} 实现，并按其 {@code type()} 返回值
 * 注册到内部Map中。调用方可通过转换类型、转换任务等维度获取对应的执行器实例。
 *
 * @author zhouxinlei
 * @since 2025-06-12 16:02:01
 */
@Component
public class DataTransformExecutorFactory {

    private final Map<DataTransformEnum, DataTransformExecutor> executorMap = Maps.newHashMap();

    /**
     * 构造函数，通过Spring自动注入所有数据转换执行器实现，并按执行器类型注册到内部Map。
     *
     * @param executors Spring容器中所有 DataTransformExecutor 实现的列表
     */
    public DataTransformExecutorFactory(final List<DataTransformExecutor> executors) {
        if (CollectionUtils.isNotEmpty(executors)) {
            executors.forEach(executor -> executorMap.put(executor.type(), executor));
        }
    }

    /**
     * 根据数据转换类型枚举获取对应的执行器实现。
     * <p>
     * 如果未找到对应类型的执行器，将抛出参数校验异常。
     *
     * @param type 数据转换类型枚举
     * @return 对应类型的数据转换执行器
     * @throws com.github.sparkzxl.core.support.ArgumentException 当指定类型没有对应的执行器实现时抛出
     */
    public DataTransformExecutor getExecutor(DataTransformEnum type) {
        DataTransformExecutor executor = executorMap.get(type);
        ArgumentAssert.notNull(executor, "未知数据转换执行器: " + ObjectUtils.defaultIfNull(type, "null"));
        return executor;
    }

    /**
     * 根据转换任务获取请求方向的执行器。
     * <p>
     * 根据转换任务的 requestTransform 标志判断请求方向使用字段映射执行器还是透传执行器。
     *
     * @param transformTask 数据转换任务配置
     * @return 请求方向的数据转换执行器
     */
    public DataTransformExecutor getRequestExecutor(TransformTask transformTask) {
        return getExecutor(resolveType(transformTask.getRequestTransform()));
    }

    /**
     * 根据转换任务获取响应方向的执行器。
     * <p>
     * 根据转换任务的 responseTransform 标志判断响应方向使用字段映射执行器还是透传执行器。
     *
     * @param transformTask 数据转换任务配置
     * @return 响应方向的数据转换执行器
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
