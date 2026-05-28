package org.apollo.data.gateway.infrastructure.framework.response;

import com.github.sparkzxl.core.base.HttpCode;
import com.github.sparkzxl.core.base.result.R;
import com.github.sparkzxl.core.support.code.ExceptionErrorCode;
import jakarta.annotation.Nonnull;
import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Wraps WebFlux controller return values for methods/classes annotated with {@code @ResponseResult}.
 */
public class ReactiveResponseResultInterceptor implements MethodInterceptor {

    @Override
    public Object invoke(@Nonnull MethodInvocation invocation) throws Throwable {
        Object result = invocation.proceed();
        if (result instanceof Mono<?> mono) {
            return mono
                    .map(this::wrap)
                    .defaultIfEmpty(R.success());
        }
        if (result instanceof Flux<?> flux) {
            return flux.map(this::wrap);
        }
        return wrap(result);
    }

    private Object wrap(Object body) {
        if (body instanceof R) {
            return body;
        }
        if (body instanceof Boolean bool && !bool) {
            return R.fail(HttpCode.FAILURE, false);
        }
        if (body instanceof Throwable) {
            return R.failDetail(ExceptionErrorCode.INTERNAL_SERVER_ERROR);
        }
        return R.success(body);
    }
}
