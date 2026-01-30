package org.apollo.data.gateway.infrastructure.repository.order;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.infrastructure.entity.order.OrderInstanceTask;
import org.apollo.data.gateway.infrastructure.entity.order.OrderInstanceTaskData;
import org.apollo.data.gateway.infrastructure.mapper.OrderInstanceTaskDataMapper;
import org.apollo.data.gateway.infrastructure.mapper.OrderInstanceTaskMapper;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceTaskRepository;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.phoenix.cache.service.GeneralCacheService;
import org.phoenix.core.context.RequestLocalContextHolder;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 订单实例任务 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
@Repository
public class OrderInstanceTaskRepositoryImpl extends ServiceImpl<OrderInstanceTaskMapper, OrderInstanceTask> implements OrderInstanceTaskRepository {

    @Autowired
    private GeneralCacheService generalCacheService;
    @Autowired
    private OrderInstanceTaskDataMapper orderInstanceTaskDataMapper;

    @Override
    public OrderInstanceTask getByTaskCode(Long orderInstanceId, String taskCode) {
        String orderInstanceTaskCacheId = StrUtil.format(CacheKeyDefinition.ORDER_INSTANCE_TASK_TENANT, RequestLocalContextHolder.getTenant(), orderInstanceId, taskCode);
        Function<String, OrderInstanceTask> loader = k -> baseMapper.selectOne(new LambdaQueryWrapper<OrderInstanceTask>()
                .eq(OrderInstanceTask::getOrderInstanceId, orderInstanceId)
                .eq(OrderInstanceTask::getTaskCode, taskCode).last("limit 1"));
        return generalCacheService.get(orderInstanceTaskCacheId, loader);
    }

    @Override
    public void updateTaskById(OrderInstanceTask orderInstanceTask) {
        Long orderInstanceId = orderInstanceTask.getOrderInstanceId();
        ArgumentAssert.notNull(orderInstanceId, "订单实例ID不能为空");
        String taskCode = orderInstanceTask.getTaskCode();
        ArgumentAssert.notEmpty(taskCode, "订单实例任务编码不能为空");
        String orderInstanceTaskCacheId = StrUtil.format(CacheKeyDefinition.ORDER_INSTANCE_TASK_TENANT, RequestLocalContextHolder.getTenant(), orderInstanceId, taskCode);
        generalCacheService.del(orderInstanceTaskCacheId);
        baseMapper.updateById(orderInstanceTask);
    }

    @Override
    public void deleteByOrderInstanceId(Long orderInstanceId) {
        List<OrderInstanceTask> orderInstanceTaskList = baseMapper.selectList(new LambdaQueryWrapper<OrderInstanceTask>()
                .eq(OrderInstanceTask::getOrderInstanceId, orderInstanceId));
        if (CollectionUtils.isEmpty(orderInstanceTaskList)) {
            return;
        }

        String orderInstanceTaskMatchCacheId = StrUtil.format(CacheKeyDefinition.ORDER_INSTANCE_TASK_TENANT_MATCH,
                RequestLocalContextHolder.getTenant(),
                orderInstanceId);
        Set<String> keys = generalCacheService.keys(orderInstanceTaskMatchCacheId);
        if (CollectionUtils.isNotEmpty(keys)) {
            keys.forEach(key -> generalCacheService.del(key));
        }
        List<Long> orderInstanceTaskIdList = orderInstanceTaskList.stream().map(OrderInstanceTask::getId).collect(Collectors.toList());
        orderInstanceTaskDataMapper.delete(new LambdaQueryWrapper<OrderInstanceTaskData>()
                .in(OrderInstanceTaskData::getOrderInstanceTaskId, orderInstanceTaskIdList));
        baseMapper.delete(new LambdaQueryWrapper<OrderInstanceTask>()
                .eq(OrderInstanceTask::getOrderInstanceId, orderInstanceId));
    }
}
