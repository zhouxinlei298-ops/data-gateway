package org.apollo.data.gateway.infrastructure.framework.datasource;

import com.google.common.collect.Maps;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * description: RPC数据源执行器工厂，根据RPC类型（如HTTP等）查找并返回对应的执行器实现。
 * <p>
 * 通过Spring自动注入所有 {@link RpcExecutor} 实现，并以 {@link RpcTypeEnum} 为键构建查找表，
 * 调用方只需传入RPC类型即可获取对应的执行器实例。
 *
 * @author zhouxinlei
 * @since 2025-06-16 15:09:06
 */
@Component
public class DataSourceFactory {

    private final Map<RpcTypeEnum, RpcExecutor> rpcExecutorHashMap = Maps.newHashMap();

    /**
     * 构造函数，Spring自动注入所有 {@link RpcExecutor} 实现，并按RPC类型注册到查找表中。
     *
     * @param workflowActionHandlers Spring容器中所有 RpcExecutor 实现，由依赖注入自动收集
     */
    public DataSourceFactory(final List<RpcExecutor> workflowActionHandlers) {
        if (CollectionUtils.isNotEmpty(workflowActionHandlers)) {
            workflowActionHandlers.forEach(workflowActionHandler -> {
                rpcExecutorHashMap.put(workflowActionHandler.getType(), workflowActionHandler);
            });
        }
    }

    /**
     * 根据RPC类型查找对应的执行器实现。
     * <p>
     * 从内部查找表中获取与指定类型匹配的 {@link RpcExecutor}，如果未找到则抛出断言异常。
     *
     * @param type RPC数据源类型枚举，如 HTTP 等
     * @return 与指定类型匹配的执行器实例
     * @throws IllegalArgumentException 当指定类型没有对应的执行器实现时抛出
     */
    public RpcExecutor getExecutor(RpcTypeEnum type) {
        RpcExecutor rpcExecutor = rpcExecutorHashMap.get(type);
        ArgumentAssert.notNull(rpcExecutor, "未知RPC数据源执行器");
        return rpcExecutor;
    }

}
