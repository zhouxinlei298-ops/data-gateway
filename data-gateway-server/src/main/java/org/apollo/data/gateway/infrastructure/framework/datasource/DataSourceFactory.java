package org.apollo.data.gateway.infrastructure.framework.datasource;

import com.google.common.collect.Maps;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * description: RPC数据源执行器工厂
 *
 * @author zhouxinlei
 * @since 2025-06-16 15:09:06
 */
@Component
public class DataSourceFactory {

    private final Map<RpcTypeEnum, RpcExecutor> rpcExecutorHashMap = Maps.newHashMap();

    public DataSourceFactory(final List<RpcExecutor> workflowActionHandlers) {
        if (CollectionUtils.isNotEmpty(workflowActionHandlers)) {
            workflowActionHandlers.forEach(workflowActionHandler -> {
                rpcExecutorHashMap.put(workflowActionHandler.getType(), workflowActionHandler);
            });
        }
    }

    public RpcExecutor getExecutor(RpcTypeEnum type) {
        RpcExecutor rpcExecutor = rpcExecutorHashMap.get(type);
        ArgumentAssert.notNull(rpcExecutor, "未知RPC数据源执行器");
        return rpcExecutor;
    }

}
