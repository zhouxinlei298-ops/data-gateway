package org.apollo.data.gateway.infrastructure.repository.order;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.apollo.data.gateway.infrastructure.entity.order.OrderInstance;
import org.apollo.data.gateway.infrastructure.entity.order.OrderWorkflowTask;
import org.apollo.data.gateway.infrastructure.mapper.OrderWorkflowTaskMapper;
import org.apollo.data.gateway.domain.repository.order.OrderWorkflowTaskRepository;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.phoenix.cache.service.GeneralCacheService;
import org.phoenix.core.context.RequestLocalContextHolder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/**
 * <p>
 * 订单工作流任务 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
@Repository
public class OrderWorkflowTaskRepositoryImpl extends ServiceImpl<OrderWorkflowTaskMapper, OrderWorkflowTask> implements OrderWorkflowTaskRepository {

    @Autowired
    private GeneralCacheService generalCacheService;

    @Override
    public List<OrderWorkflowTask> listByOrderWorkflowId(Long orderWorkflowId) {
        String orderWorkflowTaskCacheId = StrUtil.format(CacheKeyDefinition.ORDER_WORKFLOW_TASK_TENANT, RequestLocalContextHolder.getTenant(), orderWorkflowId);
        Function<String, List<OrderWorkflowTask>> loader = k -> baseMapper.selectList(new LambdaQueryWrapper<OrderWorkflowTask>()
                .eq(OrderWorkflowTask::getOrderWorkflowId, orderWorkflowId));
        return generalCacheService.get(orderWorkflowTaskCacheId, loader);
    }
}
