package org.apollo.data.gateway.infrastructure.framework.context;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * description: 请求上下文清理管理器，负责在请求处理完成后协调所有已注册的资源清理器执行清理工作。
 * <p>
 * 通过 Spring 自动注入机制收集所有 {@link ResourceCleaner} 实现，在请求结束时统一调用，
 * 避免 ThreadLocal 泄漏导致线程池复用时的数据污染问题。
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-22 11:39:29
 */
@Slf4j
@Component
public class RequestContextCleanupManager {

    /**
     * 通过 Spring 注入的所有资源清理器列表
     */
    private final List<ResourceCleaner> resourceCleaners;

    /**
     * 构造请求上下文清理管理器。
     * <p>
     * Spring 会自动注入所有 {@link ResourceCleaner} 接口的实现实例。
     * </p>
     *
     * @param resourceCleaners Spring 容器中所有注册的资源清理器实现列表
     */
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
