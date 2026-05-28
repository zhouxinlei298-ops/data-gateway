package org.apollo.data.gateway.infrastructure.framework.filter;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import org.apollo.data.gateway.infrastructure.framework.context.ReactorRequestContextHolder;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.Map;
import java.util.concurrent.Callable;

public final class ApiFilterExecutionSupport {

    private ApiFilterExecutionSupport() {
    }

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

    public static Mono<Void> runBlocking(Runnable runnable) {
        return callBlocking(() -> {
            runnable.run();
            return null;
        }).then();
    }
}
