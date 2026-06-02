package org.apollo.data.gateway.infrastructure.framework.filter;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import org.apollo.data.gateway.infrastructure.framework.context.ReactorRequestContextHolder;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.Map;
import java.util.concurrent.Callable;

/**
 * ApiFilter 链路中的阻塞任务执行辅助类。
 * <p>
 * `/openapi/**` 热点链路整体以 Reactor {@link Mono} 组合执行，但部分存量能力仍依赖同步
 * MyBatis、MongoDB、缓存访问或 CPU 密集型转换。该类统一将这些同步任务切换到
 * {@link Schedulers#boundedElastic()}，避免阻塞调用方所在的 Reactor 线程。
 * <p>
 * 同时，任务执行前会从 Reactor Context 中恢复 {@link RequestLocalContextHolder}
 * 所需的请求上下文，并在任务结束后清理线程本地变量，保证跨线程执行时仍能读取租户、
 * 用户等请求级信息。
 */
public final class ApiFilterExecutionSupport {

    private ApiFilterExecutionSupport() {
    }

    /**
     * 在 boundedElastic 调度器上执行会返回结果的阻塞任务。
     * <p>
     * 调用时会先读取当前 Reactor Context 中保存的请求上下文，随后在实际执行
     * {@code callable} 的工作线程中写入 {@link RequestLocalContextHolder}。
     * 任务完成或异常退出后会清理线程本地上下文，避免上下文泄漏到后续任务。
     *
     * @param callable 需要在线程池中执行的阻塞任务
     * @param <T>      任务返回值类型
     * @return 延迟执行的 Mono，订阅后在 boundedElastic 上运行任务并发出返回值
     */
    public static <T> Mono<T> callBlocking(Callable<T> callable) {
        return Mono.deferContextual(contextView -> {
            Map<String, Object> localMap = ReactorRequestContextHolder.getContextMap(contextView);
            return Mono.fromCallable(() -> {
                RequestLocalContextHolder.setLocalMap(localMap);
                try {
                    return callable.call();
                } finally {
                    RequestLocalContextHolder.remove();
                }
            }).subscribeOn(Schedulers.boundedElastic());
        });
    }

    /**
     * 在 boundedElastic 调度器上执行无返回值的阻塞任务。
     * <p>
     * 该方法复用 {@link #callBlocking(Callable)} 的上下文恢复和清理逻辑，
     * 适用于只产生副作用的同步操作，例如校验、解密、数据结构写入或仓储调用。
     *
     * @param runnable 需要在线程池中执行的阻塞任务
     * @return 延迟执行的 Mono，任务完成后发出完成信号
     */
    public static Mono<Void> runBlocking(Runnable runnable) {
        return callBlocking(() -> {
            runnable.run();
            return null;
        }).then();
    }
}
