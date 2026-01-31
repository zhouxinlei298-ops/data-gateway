package org.apollo.data.gateway.infrastructure.framework.context;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * description: 请求上下文清理管理器，负责协调所有资源清理工作
 *
 * @author zhouxinlei
 * @since 2025-06-22 11:39:29
 */
@Slf4j
@Component
public class RequestContextCleanupManager {

    private final List<ResourceCleaner> resourceCleaners;

    @Autowired
    public RequestContextCleanupManager(List<ResourceCleaner> resourceCleaners) {
        this.resourceCleaners = resourceCleaners;
    }

    /**
     * 执行所有注册的资源清理器
     */
    public void cleanupAll() {
        for (ResourceCleaner cleaner : resourceCleaners) {
            try {
                cleaner.cleanup();
            } catch (Exception e) {
                // 清理失败可能导致ThreadLocal泄漏，线程池复用时会产生数据污染
                log.error("资源清理失败 | cleaner: {} | 可能导致ThreadLocal泄漏和数据污染",
                        cleaner.getClass().getSimpleName(), e);
            }
        }
    }
}
