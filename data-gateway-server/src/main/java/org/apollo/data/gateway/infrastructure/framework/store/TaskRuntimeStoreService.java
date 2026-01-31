package org.apollo.data.gateway.infrastructure.framework.store;

import com.google.common.collect.Lists;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceRepository;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceTaskDataRepository;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceTaskRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskInstanceRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskLogRepository;
import org.apollo.data.gateway.infrastructure.entity.order.OrderData;
import org.apollo.data.gateway.infrastructure.entity.order.OrderInstance;
import org.apollo.data.gateway.infrastructure.entity.order.OrderInstanceTask;
import org.apollo.data.gateway.infrastructure.entity.order.OrderInstanceTaskData;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskInstance;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskLog;
import org.apollo.data.gateway.infrastructure.framework.notice.AlarmSendNoticeService;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.apollo.gateway.common.enums.TaskTypeEnum;
import org.phoenix.core.thread.ThreadPoolExecutorFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PreDestroy;

import java.time.LocalDate;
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
 * description: 任务运行持久化 服务类
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-01-30 10:01
 */
@Slf4j
@Component
public class TaskRuntimeStoreService {

    @Autowired
    private TransformTaskInstanceRepository transformTaskInstanceRepository;
    @Autowired
    private TransformTaskLogRepository transformTaskLogRepository;
    @Autowired
    private AlarmSendNoticeService alarmSendNoticeService;
    @Autowired
    private OrderInstanceRepository orderInstanceRepository;
    @Autowired
    private OrderInstanceTaskRepository orderInstanceTaskRepository;
    @Autowired
    private OrderInstanceTaskDataRepository orderInstanceTaskDataRepository;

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
                                List<TransformTaskInstance> taskInstances,
                                List<TransformTaskLog> taskLogs) {
        // ===== 1. 保存任务实例 =====
        saveTransformTaskInstance(taskInstances);
        // ===== 2. 保存更新订单任务实例 =====
        saveOrUpdateOrderInstance(orderData, taskInstances);
        // ===== 3. 日志处理与告警通知 =====
        saveTransformTaskLogs(taskLogs);
    }


    private void saveTransformTaskLogs(List<TransformTaskLog> taskLogs) {
        if (CollectionUtils.isNotEmpty(taskLogs)) {
            try {
                transformTaskLogRepository.saveBatch(taskLogs);
                log.debug("成功保存 {} 条任务日志", taskLogs.size());
            } catch (Exception e) {
                log.error("保存任务日志失败", e);
                throw new RuntimeException("保存任务日志失败", e);
            }
            // 异步/隔离发送通知，避免单条失败阻断整体
            CompletableFuture.runAsync(() -> taskLogs.forEach(taskLog -> {
                try {
                    alarmSendNoticeService.sendNotice(taskLog);
                } catch (Exception e) {
                    log.warn("发送告警通知失败 | logId: {}", taskLog.getId(), e);
                }
            }), executorService);
        }
    }

    private void saveTransformTaskInstance(List<TransformTaskInstance> taskInstances) {
        if (CollectionUtils.isNotEmpty(taskInstances)) {
            try {
                transformTaskInstanceRepository.saveBatch(taskInstances);
                log.debug("成功批量更新 {} 个任务实例状态", taskInstances.size());
            } catch (Exception e) {
                log.error("批量更新任务实例状态失败", e);
                throw new RuntimeException("批量更新任务实例状态失败", e);
            }
        }
    }

    private void saveOrUpdateOrderInstance(OrderData orderData,
                                           List<TransformTaskInstance> taskInstances) {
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
        OrderInstanceTask currentTask = orderData.getCurrentTask();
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
        List<Long> taskInstanceIdList = taskInstances.stream().map(TransformTaskInstance::getId).collect(Collectors.toList());
        List<OrderInstanceTaskData> orderInstanceTaskDataList = getOrderInstanceTaskDataList(taskInstanceIdList, currentTask);
        try {
            OrderInstance orderInstance = orderData.getOrderInstance();
            if (orderData.isSaveFlag()) {
                // 创建模式：保存主实例 + 任务列表 + 当前任务
                orderInstanceRepository.saveOrUpdate(orderInstance);
                log.debug("订单实例 {} 已创建", orderInstance.getId());

                orderInstanceTaskRepository.saveOrUpdate(currentTask);
                log.debug("当前订单任务 {} 已保存 | 状态: {}", currentTask.getId(), currentTask.getTaskStatus());

                if (CollectionUtils.isNotEmpty(orderData.getTaskList())) {
                    orderInstanceTaskRepository.saveOrUpdateBatch(orderData.getTaskList());
                    log.debug("订单实例任务列表（{}项）已保存", orderData.getTaskList().size());
                }
            } else {
                // 更新模式：仅更新当前任务；若为成功结束任务，更新订单主状态
                if (TaskTypeEnum.END_TASK.getCode().equals(currentTask.getTaskType())
                        && !hasFailure) {
                    orderInstance.setOrderStatus(true);
                    orderInstanceRepository.updateStatusById(orderInstance);
                    log.debug("订单实例 {} 状态已更新为完成", orderInstance.getId());
                }
                orderInstanceTaskRepository.updateTaskById(currentTask);
                log.debug("订单实例任务 {} 状态已更新 | 状态: {}", currentTask.getId(), currentTask.getTaskStatus());
            }
            // 保存任务明细数据
            if (CollectionUtils.isNotEmpty(orderInstanceTaskDataList)) {
                orderInstanceTaskDataRepository.saveBatch(orderInstanceTaskDataList);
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
     * @return List<OrderInstanceTaskData>
     */
    private List<OrderInstanceTaskData> getOrderInstanceTaskDataList(List<Long> taskInstanceIdList, OrderInstanceTask currentTask) {
        List<OrderInstanceTaskData> orderInstanceTaskDataList = Lists.newArrayList();
        for (Long taskInstanceId : taskInstanceIdList) {
            OrderInstanceTaskData orderInstanceTaskData = new OrderInstanceTaskData();
            orderInstanceTaskData.setOrderInstanceTaskId(currentTask.getId());
            orderInstanceTaskData.setMonth(LocalDate.now());
            orderInstanceTaskData.setTaskInstanceId(taskInstanceId);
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
