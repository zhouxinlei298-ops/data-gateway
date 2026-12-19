package org.apollo.data.gateway.infrastructure.framework.service;

import com.github.sparkzxl.core.thread.ThreadPoolExecutorFactory;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.framework.notice.AlarmSendNoticeService;
import org.apollo.data.gateway.infrastructure.repository.mongo.TransformTaskInstanceMongoRepository;
import org.apollo.data.gateway.infrastructure.repository.mongo.TransformTaskLogMongoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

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

    private final ExecutorService executorService = ThreadPoolExecutorFactory.getThreadPoolExecutor(
            1,
            2,
            5,
            50, "notice-thread-pool", new ThreadPoolExecutor.CallerRunsPolicy());
    @Autowired
    private TransformTaskInstanceMongoRepository transformTaskInstanceMongoRepository;
    @Autowired
    private TransformTaskLogMongoRepository transformTaskLogMongoRepository;
    @Autowired
    private AlarmSendNoticeService alarmSendNoticeService;

    /**
     * 保存任务产生数据
     *
     * @param taskInstances 任务实例列表
     * @param taskLogs      任务实例日志列表
     */
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 60, rollbackFor = Exception.class)
    public void saveRuntimeData(List<TransformTaskInstanceDocument> taskInstances,
                                List<TransformTaskLogDocument> taskLogs) {
        // createdAt 为 TTL 索引基准时间字段（365 天滚动过期），写入时缺失则统一补写
        LocalDateTime now = LocalDateTime.now();
        // ===== 1. 保存任务实例 =====
        saveTransformTaskInstance(taskInstances, now);
        // ===== 2. 日志处理与告警通知 =====
        saveTransformTaskLogs(taskLogs, now);
    }


    private void saveTransformTaskLogs(List<TransformTaskLogDocument> taskLogs, LocalDateTime now) {
        if (CollectionUtils.isNotEmpty(taskLogs)) {
            taskLogs.forEach(log -> {
                if (log.getCreatedAt() == null) {
                    log.setCreatedAt(now);
                }
            });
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

    private void saveTransformTaskInstance(List<TransformTaskInstanceDocument> taskInstances, LocalDateTime now) {
        if (CollectionUtils.isNotEmpty(taskInstances)) {
            taskInstances.forEach(inst -> {
                if (inst.getCreatedAt() == null) {
                    inst.setCreatedAt(now);
                }
            });
            try {
                transformTaskInstanceMongoRepository.saveAll(taskInstances);
                log.debug("成功批量更新 {} 个任务实例状态", taskInstances.size());
            } catch (Exception e) {
                log.error("批量更新任务实例状态失败", e);
                throw new RuntimeException("批量更新任务实例状态失败", e);
            }
        }
    }

    /**
     * 应用关闭时优雅关闭线程池
     */
    @PreDestroy
    public void shutdown() {
        if (executorService != null && !executorService.isShutdown()) {
            log.debug("开始关闭告警通知线程池...");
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
                    log.debug("告警通知线程池已成功关闭");
                }
            } catch (InterruptedException e) {
                log.warn("告警通知线程池关闭过程中被中断", e);
                executorService.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }
}
