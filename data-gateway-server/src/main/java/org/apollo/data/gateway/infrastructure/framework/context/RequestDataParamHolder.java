package org.apollo.data.gateway.infrastructure.framework.context;

import com.alibaba.ttl.TransmittableThreadLocal;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.springframework.stereotype.Component;

import javax.annotation.PreDestroy;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * description: 使用对象池管理RequestDataParam对象，减少GC压力
 *
 * @author zhouxinlei
 * @since 2025-07-20 15:09:31
 */
@Component
public class RequestDataParamHolder {

    // 使用ThreadLocal存储每个线程的RequestDataParam实例
    private static final ThreadLocal<RequestDataParam> PARAM_HOLDER = TransmittableThreadLocal.withInitial(RequestDataParam::new);

    // 线程计数器，用于监控每个线程使用对象的次数
    private static final ConcurrentMap<Long, AtomicInteger> THREAD_COUNTER = new ConcurrentHashMap<>();

    // 对象使用阈值，达到此值时重置对象
    private static final int USAGE_THRESHOLD = 1000;

    /**
     * 获取RequestDataParam实例
     */
    public static RequestDataParam get() {
        long threadId = Thread.currentThread().getId();
        AtomicInteger counter = THREAD_COUNTER.computeIfAbsent(threadId, k -> new AtomicInteger(0));

        // 当达到阈值时，重置当前线程的RequestDataParam
        if (counter.incrementAndGet() >= USAGE_THRESHOLD) {
            reset();
            counter.set(0);
        }

        return PARAM_HOLDER.get();
    }

    /**
     * 重置当前线程的RequestDataParam
     */
    public static void reset() {
        PARAM_HOLDER.remove();
    }

    /**
     * 清理所有资源，在应用关闭时调用
     */
    @PreDestroy
    public void destroy() {
        PARAM_HOLDER.remove();
        THREAD_COUNTER.clear();
    }
}
