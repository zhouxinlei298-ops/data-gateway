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
 * Reactive 环境下的响应结果自动包装拦截器
 * <p>
 * 对标注了 {@code @ResponseResult} 的 Controller 方法的返回值进行统一包装：
 * <ul>
 *   <li>{@link Mono} 类型：在 Mono 内部调用 {@link #wrap} 进行包装</li>
 *   <li>{@link Flux} 类型：在 Flux 内部调用 {@link #wrap} 进行包装</li>
 *   <li>其他类型：直接调用 {@link #wrap} 进行包装</li>
 * </ul>
 * 最终将原始返回值包装为统一的 {@code R<T>} 响应格式。
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-10
 */
public class ReactiveResponseResultInterceptor implements MethodInterceptor {

    /**
     * 拦截方法调用，根据返回值类型进行响应式或同步包装
     *
     * @param invocation 方法调用上下文
     * @return 包装后的返回值（可能是 {@link Mono}、{@link Flux} 或普通对象）
     * @throws Throwable 方法执行异常
     */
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

    /**
     * 将原始返回值包装为 {@code R<T>} 格式
     * <ul>
     *   <li>已是 {@link R} 类型：直接返回，不重复包装</li>
     *   <li>{@link Boolean} 且为 false：包装为失败响应</li>
     *   <li>{@link Throwable}：包装为内部错误响应</li>
     *   <li>其他：包装为成功响应</li>
     * </ul>
     *
     * @param body 原始方法返回值
     * @return 包装后的 {@code R} 对象
     */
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
