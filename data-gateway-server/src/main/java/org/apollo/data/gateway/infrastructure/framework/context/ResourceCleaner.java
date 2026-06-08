package org.apollo.data.gateway.infrastructure.framework.context;

/**
 * description: 资源清理接口，用于在请求处理完成后执行资源释放和上下文清理操作。
 * <p>
 * 实现 {@code ResourceCleaner} 接口的 Spring Bean 会被 {@link RequestContextCleanupManager}
 * 自动收集，并在请求结束时统一调度执行清理逻辑，防止 ThreadLocal 泄漏和资源残留。
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-22 11:37:34
 */
public interface ResourceCleaner {

    /**
     * 执行资源清理操作。
     * <p>
     * 实现类应在此方法中释放当前请求持有的资源，例如清除 ThreadLocal 变量、
     * 关闭流或连接、重置线程状态等。该方法不应抛出异常，异常会被
     * {@link RequestContextCleanupManager} 捕获并记录日志。
     * </p>
     */
    void cleanup();
}
