package org.apollo.data.gateway.infrastructure.framework.service;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.google.common.collect.Lists;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceRepository;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceTaskRepository;
import org.apollo.data.gateway.domain.repository.order.OrderWorkflowRepository;
import org.apollo.data.gateway.domain.repository.order.OrderWorkflowTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceTaskDocument;
import org.apollo.data.gateway.infrastructure.entity.order.OrderData;
import org.apollo.data.gateway.infrastructure.entity.order.OrderWorkflow;
import org.apollo.data.gateway.infrastructure.entity.order.OrderWorkflowTask;
import com.github.sparkzxl.cache.service.CacheService;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.lock.annotation.DistributedLock;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 订单匹配服务
 * <p>
 * 从 RequestDataOrderMatchingApiFilter 中提取的订单实例管理逻辑，
 * 使用 @DistributedLock 防止并发场景下同一订单号重复创建。
 *
 * @author zhouxinlei
 * @since 2026-04-17
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderMatchingService {

    private final OrderInstanceRepository orderInstanceRepository;
    private final OrderInstanceTaskRepository orderInstanceTaskRepository;
    private final OrderWorkflowRepository orderWorkflowRepository;
    private final OrderWorkflowTaskRepository orderWorkflowTaskRepository;
    private final CacheService cacheService;

    /**
     * 获取或创建订单实例（分布式锁保护）
     * <p>
     * lock key = lock:orderMatching:{orderNo}，按订单号粒度加锁，
     * 保证同一订单号同一时间只有一个线程执行创建/更新操作。
     *
     * @param orderNo   订单号
     * @param orderName 订单名称
     * @param taskCode  任务编码
     * @return OrderData，无匹配工作流时返回 null
     */
    @DistributedLock(name = "orderMatching", keys = {"#orderNo"}, expire = 10000, acquireTimeout = 3000)
    public OrderData getOrCreateOrderInstance(String orderNo, String orderName, String taskCode) {
        OrderInstanceDocument orderInstance = orderInstanceRepository.getByOrderNo(orderNo);

        if (orderInstance == null) {
            return createNewOrderWithTasks(orderNo, orderName, taskCode);
        } else {
            return updateExistingOrderInstance(orderInstance, taskCode);
        }
    }

    private OrderData createNewOrderWithTasks(String orderNo, String orderName, String taskCode) {
        OrderWorkflow orderWorkflow = orderWorkflowRepository.getBySubjectModelCode(taskCode);
        if (ObjectUtils.isEmpty(orderWorkflow)) {
            return null;
        }

        Long orderInstanceId = IdUtil.getSnowflakeNextId();
        String tenantId = RequestLocalContextHolder.getTenantId();

        OrderInstanceDocument orderInstance = new OrderInstanceDocument();
        orderInstance.setId(orderInstanceId);
        orderInstance.setTenantId(tenantId);
        orderInstance.setOrderNo(orderNo);
        orderInstance.setOrderName(orderName);
        orderInstance.setWorkflowDefinitionKey(orderWorkflow.getWorkflowDefinitionKey());
        orderInstance.setWorkflowName(orderWorkflow.getWorkflowName());

        List<OrderWorkflowTask> orderWorkflowTaskList = orderWorkflowTaskRepository.listByOrderWorkflowId(orderWorkflow.getId());
        List<OrderInstanceTaskDocument> orderInstanceTaskList = buildOrderInstanceTaskList(orderInstanceId, tenantId, orderWorkflowTaskList, taskCode);
        OrderInstanceTaskDocument currentTask = findCurrentTask(orderInstanceId, tenantId, orderWorkflowTaskList, taskCode);

        // 立即持久化到 MongoDB，避免跨 Filter 传递期间数据丢失
        orderInstanceRepository.save(orderInstance);
        log.info("订单实例 {} 已创建 | orderNo: {}", orderInstanceId, orderNo);

        orderInstanceTaskRepository.save(currentTask);
        log.debug("当前订单任务 {} 已保存 | 状态: {}", currentTask.getId(), currentTask.getTaskStatus());

        if (CollectionUtils.isNotEmpty(orderInstanceTaskList)) {
            orderInstanceTaskRepository.saveAll(orderInstanceTaskList);
            log.debug("订单实例任务列表（{}项）已保存", orderInstanceTaskList.size());
        }

        // 回填 Redis 缓存，避免下次请求穿透到 MongoDB
        String orderCacheId = StrUtil.format(CacheKeyDefinition.ORDER_INSTANCE_TENANT, tenantId, orderNo);
        cacheService.set(orderCacheId, orderInstance);
        String taskCacheId = StrUtil.format(CacheKeyDefinition.ORDER_INSTANCE_TASK_TENANT,
                tenantId, orderInstanceId, taskCode);
        cacheService.set(taskCacheId, currentTask);

        OrderData orderData = new OrderData();
        orderData.setOrderInstance(orderInstance);
        orderData.setTaskList(orderInstanceTaskList);
        orderData.setCurrentTask(currentTask);
        orderData.setSaveFlag(true);

        return orderData;
    }

    private OrderData updateExistingOrderInstance(OrderInstanceDocument orderInstance, String taskCode) {
        OrderInstanceTaskDocument currentOrderInstanceTask = orderInstanceTaskRepository.getByTaskCode(orderInstance.getId(), taskCode);

        OrderData orderData = new OrderData();
        orderData.setOrderInstance(orderInstance);
        orderData.setCurrentTask(currentOrderInstanceTask);
        orderData.setSaveFlag(false);

        return orderData;
    }

    private OrderInstanceTaskDocument findCurrentTask(Long orderInstanceId,
                                                      String tenantId,
                                                      List<OrderWorkflowTask> orderWorkflowTaskList,
                                                      String taskCode) {
        for (OrderWorkflowTask orderWorkflowTask : orderWorkflowTaskList) {
            if (taskCode.equals(orderWorkflowTask.getTaskCode())) {
                return buildOrderInstanceTaskDocument(orderInstanceId,
                        tenantId,
                        orderWorkflowTask,
                        TaskStatusEnum.HANDING.getCode());
            }
        }
        return null;
    }

    private OrderInstanceTaskDocument buildOrderInstanceTaskDocument(Long orderInstanceId,
                                                                     String tenantId,
                                                                     OrderWorkflowTask orderWorkflowTask,
                                                                     Integer taskStatus) {
        OrderInstanceTaskDocument currentTask = new OrderInstanceTaskDocument();
        currentTask.setId(IdUtil.getSnowflakeNextId());
        currentTask.setTenantId(tenantId);
        currentTask.setOrderInstanceId(orderInstanceId);
        currentTask.setTaskType(orderWorkflowTask.getTaskType());
        currentTask.setTaskCode(orderWorkflowTask.getTaskCode());
        currentTask.setTaskName(orderWorkflowTask.getTaskName());
        currentTask.setTaskStatus(taskStatus);
        currentTask.setSort(orderWorkflowTask.getSort());
        return currentTask;
    }

    private List<OrderInstanceTaskDocument> buildOrderInstanceTaskList(Long orderInstanceId,
                                                                       String tenantId,
                                                                       List<OrderWorkflowTask> orderWorkflowTaskList,
                                                                       String currentTaskCode) {
        List<OrderInstanceTaskDocument> orderInstanceTaskList = Lists.newArrayList();

        for (OrderWorkflowTask orderWorkflowTask : orderWorkflowTaskList) {
            if (currentTaskCode.equals(orderWorkflowTask.getTaskCode())) {
                continue;
            }
            OrderInstanceTaskDocument orderInstanceTask = buildOrderInstanceTaskDocument(orderInstanceId,
                    tenantId,
                    orderWorkflowTask,
                    TaskStatusEnum.IN_HAND.getCode());
            orderInstanceTaskList.add(orderInstanceTask);
        }

        return orderInstanceTaskList;
    }
}
