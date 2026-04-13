package org.apollo.data.gateway.infrastructure.framework.store;

import com.google.common.collect.Lists;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceTaskDataDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceTaskDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.entity.order.OrderData;
import org.apollo.data.gateway.infrastructure.framework.notice.AlarmSendNoticeService;
import org.apollo.data.gateway.infrastructure.repository.mongo.OrderInstanceMongoRepository;
import org.apollo.data.gateway.infrastructure.repository.mongo.OrderInstanceTaskDataMongoRepository;
import org.apollo.data.gateway.infrastructure.repository.mongo.OrderInstanceTaskMongoRepository;
import org.apollo.data.gateway.infrastructure.repository.mongo.TransformTaskInstanceMongoRepository;
import org.apollo.data.gateway.infrastructure.repository.mongo.TransformTaskLogMongoRepository;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.apollo.gateway.common.enums.TaskTypeEnum;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.thread.ThreadPoolExecutorFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.PreDestroy;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 任务运行持久化 服务类
 * 全部数据存储在 MongoDB 中，支持 MongoDB 多文档事务
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-01-30 10:01
 */
@Slf4j
@Component
public class TaskRuntimeStoreService {

    @Autowired
    private TransformTaskInstanceMongoRepository transformTaskInstanceMongoRepository;
    @Autowired
    private TransformTaskLogMongoRepository transformTaskLogMongoRepository;
    @Autowired
    private AlarmSendNoticeService alarmSendNoticeService;
    @Autowired
    private OrderInstanceMongoRepository orderInstanceMongoRepository;
    @Autowired
    private OrderInstanceTaskMongoRepository orderInstanceTaskMongoRepository;
    @Autowired
    private OrderInstanceTaskDataMongoRepository orderInstanceTaskDataMongoRepository;
    @Autowired
    private MongoTemplate mongoTemplate;

    private final ExecutorService executorService = ThreadPoolExecutorFactory.getThreadPoolExecutor(
            1,
            2,
            5,
            50, "notice-thread-pool", new ThreadPoolExecutor.CallerRunsPolicy());


    /**
     * 保存任务产生数据
     *
     * @param orderData     订单数据
     * @param taskInstances 任务实例列表
     * @param taskLogs      任务实例日志列表
     */
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 60, rollbackFor = Exception.class)
    public void saveRuntimeData(OrderData orderData,
                                List<TransformTaskInstanceDocument> taskInstances,
                                List<TransformTaskLogDocument> taskLogs) {
        // 设置过期时间：30天后自动删除
        LocalDateTime ttlDateTime = LocalDateTime.now();
        // ===== 1. 保存任务实例 =====
        saveTransformTaskInstance(taskInstances, ttlDateTime);
        // ===== 2. 保存更新订单任务实例 =====
        saveOrUpdateOrderInstance(orderData, taskInstances);
        // ===== 3. 日志处理与告警通知 =====
        saveTransformTaskLogs(taskLogs, ttlDateTime);
    }


    private void saveTransformTaskLogs(List<TransformTaskLogDocument> taskLogs, LocalDateTime ttlDateTime) {
        if (CollectionUtils.isNotEmpty(taskLogs)) {
            taskLogs.forEach(log -> log.setExpireAt(ttlDateTime));
            try {
                transformTaskLogMongoRepository.saveAll(taskLogs);
                log.debug("成功保存 {} 条任务日志", taskLogs.size());
            } catch (Exception e) {
                log.error("保存任务日志失败", e);
                throw new RuntimeException("保存任务日志失败", e);
            }
            // 异步/隔离发送通知，避免单条失败阻断整体
            CompletableFuture.runAsync(() -> taskLogs.forEach(taskLog -> {
                try {
                    // 注意：AlarmSendNoticeService 需要适配接收 TransformTaskLogDocument
                    // 这里保持原有逻辑，具体适配在 AlarmSendNoticeService 内部处理
                    alarmSendNoticeService.sendNotice(taskLog);
                } catch (Exception e) {
                    log.warn("发送告警通知失败 | logId: {}", taskLog.getId(), e);
                }
            }), executorService);
        }
    }

    private void saveTransformTaskInstance(List<TransformTaskInstanceDocument> taskInstances, LocalDateTime ttlDateTime) {
        if (CollectionUtils.isNotEmpty(taskInstances)) {
            taskInstances.forEach(inst -> inst.setExpireAt(ttlDateTime));
            try {
                transformTaskInstanceMongoRepository.saveAll(taskInstances);
                log.debug("成功批量更新 {} 个任务实例状态", taskInstances.size());
            } catch (Exception e) {
                log.error("批量更新任务实例状态失败", e);
                throw new RuntimeException("批量更新任务实例状态失败", e);
            }
        }
    }

    private void saveOrUpdateOrderInstance(OrderData orderData,
                                           List<TransformTaskInstanceDocument> taskInstances) {
        if (ObjectUtils.isEmpty(orderData) || ObjectUtils.isEmpty(orderData.getOrderInstance())
                || ObjectUtils.isEmpty(orderData.getCurrentTask()) || CollectionUtils.isEmpty(taskInstances)) {
            String errorMsg = String.format(
                    "参数校验失败 | orderData=%s, orderInstance=%s, currentTask=%s, taskInstancesSize=%d",
                    orderData == null ? "null" : "valid",
                    orderData != null && orderData.getOrderInstance() == null ? "null" : "valid",
                    orderData != null && orderData.getCurrentTask() == null ? "null" : "valid",
                    taskInstances == null ? 0 : taskInstances.size()
            );
            log.warn(errorMsg);
            return;
        }
        OrderInstanceTaskDocument currentTask = orderData.getCurrentTask();
        boolean hasFailure = taskInstances.stream().anyMatch(x -> Objects.equals(x.getStatus(), TaskStatusEnum.FAILED.getCode()));
        if (hasFailure) {
            currentTask.setTaskStatus(TaskStatusEnum.FAILED.getCode());
            currentTask.setTaskComment("推送失败");
        } else {
            currentTask.setTaskStatus(TaskStatusEnum.SUCCESS.getCode());
            currentTask.setTaskComment("推送成功");
            currentTask.setFinishTime(LocalDateTime.now());
        }
        // 构建任务数据关联
        List<Long> taskInstanceIdList = taskInstances.stream().map(TransformTaskInstanceDocument::getId).collect(Collectors.toList());
        List<OrderInstanceTaskDataDocument> orderInstanceTaskDataList = getOrderInstanceTaskDataList(taskInstanceIdList, currentTask);
        try {
            OrderInstanceDocument orderInstance = orderData.getOrderInstance();
            if (orderData.isSaveFlag()) {
                // 创建模式：保存主实例 + 任务列表 + 当前任务
                orderInstanceMongoRepository.save(orderInstance);
                log.debug("订单实例 {} 已创建", orderInstance.getId());

                orderInstanceTaskMongoRepository.save(currentTask);
                log.debug("当前订单任务 {} 已保存 | 状态: {}", currentTask.getId(), currentTask.getTaskStatus());

                if (CollectionUtils.isNotEmpty(orderData.getTaskList())) {
                    orderInstanceTaskMongoRepository.saveAll(orderData.getTaskList());
                    log.debug("订单实例任务列表（{}项）已保存", orderData.getTaskList().size());
                }
            } else {
                // 更新模式：仅更新当前任务；若为成功结束任务，更新订单主状态
                if (TaskTypeEnum.END_TASK.getCode().equals(currentTask.getTaskType())
                        && !hasFailure) {
                    orderInstance.setOrderStatus(true);
                    orderInstanceMongoRepository.save(orderInstance);
                    log.debug("订单实例 {} 状态已更新为完成", orderInstance.getId());
                }
                orderInstanceTaskMongoRepository.save(currentTask);
                log.debug("订单实例任务 {} 状态已更新 | 状态: {}", currentTask.getId(), currentTask.getTaskStatus());
            }
            // 保存任务明细数据
            if (CollectionUtils.isNotEmpty(orderInstanceTaskDataList)) {
                orderInstanceTaskDataMongoRepository.saveAll(orderInstanceTaskDataList);
                log.debug("订单任务明细数据（{}条）已保存", orderInstanceTaskDataList.size());
            }
            log.info("订单实例 {} 任务状态处理完成 | 当前任务ID: {}, 最终状态: {}",
                    orderInstance.getId(),
                    currentTask.getId(),
                    currentTask.getTaskStatus());
        } catch (Exception e) {
            log.error("更新订单任务状态失败 | orderId: {}",
                    Optional.of(orderData).map(OrderData::getOrderInstance).map(oi -> String.valueOf(oi.getId())).orElse("N/A"), e);
            throw new RuntimeException("订单任务更新失败", e);

        }
    }

    /**
     * 组装获取订单实例任务数据
     *
     * @param taskInstanceIdList 任务实例ID集合
     * @param currentTask        订单实例任务
     * @return List<OrderInstanceTaskDataDocument>
     */
    private List<OrderInstanceTaskDataDocument> getOrderInstanceTaskDataList(List<Long> taskInstanceIdList, OrderInstanceTaskDocument currentTask) {
        List<OrderInstanceTaskDataDocument> orderInstanceTaskDataList = Lists.newArrayList();
        for (Long taskInstanceId : taskInstanceIdList) {
            OrderInstanceTaskDataDocument orderInstanceTaskData = new OrderInstanceTaskDataDocument();
            orderInstanceTaskData.setOrderInstanceTaskId(currentTask.getId());
            orderInstanceTaskData.setTaskInstanceId(taskInstanceId);
            orderInstanceTaskData.setTenantId(RequestLocalContextHolder.getTenantId());
            orderInstanceTaskDataList.add(orderInstanceTaskData);
        }
        return orderInstanceTaskDataList;
    }

    /**
     * 应用关闭时优雅关闭线程池
     */
    @PreDestroy
    public void shutdown() {
        if (executorService != null && !executorService.isShutdown()) {
            log.info("开始关闭告警通知线程池...");
            executorService.shutdown();
            try {
                // 等待现有任务完成，最多等待30秒
                if (!executorService.awaitTermination(30, TimeUnit.SECONDS)) {
                    log.warn("告警通知线程池未能在30秒内完成，强制关闭");
                    executorService.shutdownNow();
                    // 等待任务响应中断
                    if (!executorService.awaitTermination(10, TimeUnit.SECONDS)) {
                        log.error("告警通知线程池强制关闭失败");
                    }
                } else {
                    log.info("告警通知线程池已成功关闭");
                }
            } catch (InterruptedException e) {
                log.warn("告警通知线程池关闭过程中被中断", e);
                executorService.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }
}
