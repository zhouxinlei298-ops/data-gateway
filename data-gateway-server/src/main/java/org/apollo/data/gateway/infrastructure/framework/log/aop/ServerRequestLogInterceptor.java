package org.apollo.data.gateway.infrastructure.framework.log.aop;

import cn.hutool.core.exceptions.ExceptionUtil;
import cn.hutool.core.map.MapUtil;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.json.JsonUtils;
import com.github.sparkzxl.core.spring.SpringContextUtils;
import com.github.sparkzxl.core.util.AopUtil;
import com.github.sparkzxl.core.util.TraceContextUtils;
import com.github.sparkzxl.log.entity.RequestInfoLog;
import com.github.sparkzxl.log.event.HttpRequestLogEvent;
import jakarta.annotation.Nonnull;
import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.infrastructure.framework.log.annotation.ServerRequestLog;
import org.apollo.data.gateway.infrastructure.framework.utils.ServerRequestUtils;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * AOP方法拦截器，用于处理标注了{@link ServerRequestLog}注解的WebFlux响应式方法请求日志。
 * 支持Mono和Flux返回类型的异步日志记录，在响应成功或失败时自动发布请求日志事件。
 * 日志内容包括：请求URL、HTTP方法、客户端IP、请求参数、响应结果、耗时、异常堆栈等。
 *
 * @author zhouxinlei
 */
public class ServerRequestLogInterceptor implements MethodInterceptor {

    /**
     * 异常堆栈信息的最大长度限制
     */
    private static final int MAX_LENGTH = 65535;

    /**
     * 拦截标注了{@link ServerRequestLog}的方法调用，构建请求日志并在方法执行完成后发布日志事件。
     * 对于Mono/Flux返回类型，会在响应式流完成或出错时异步记录日志。
     *
     * @param invocation AOP方法调用上下文
     * @return 方法执行结果（可能是Mono/Flux或普通对象）
     * @throws Throwable 方法执行过程中抛出的异常
     */
    @Override
    public Object invoke(@Nonnull MethodInvocation invocation) throws Throwable {
        Method method = invocation.getMethod();
        ServerRequestLog serverRequestLog = method.getAnnotation(ServerRequestLog.class);
        if (serverRequestLog == null || !serverRequestLog.enabled()) {
            return invocation.proceed();
        }

        RequestInfoLog requestInfoLog = buildRequestInfoLog(invocation, serverRequestLog);
        Object result;
        try {
            result = invocation.proceed();
        } catch (Throwable e) {
            publishError(requestInfoLog, e);
            throw e;
        }

        if (result instanceof Mono<?> mono) {
            return mono
                    .doOnSuccess(value -> publishSuccess(requestInfoLog, serverRequestLog, value))
                    .doOnError(error -> publishError(requestInfoLog, error));
        }
        if (result instanceof Flux<?> flux) {
            return flux
                    .doOnComplete(() -> publishSuccess(requestInfoLog, serverRequestLog, null))
                    .doOnError(error -> publishError(requestInfoLog, error));
        }

        publishSuccess(requestInfoLog, serverRequestLog, result);
        return result;
    }

    /**
     * 构建请求信息日志对象，提取请求URL、HTTP方法、客户端IP、类方法名等信息。
     * 根据注解配置决定是否记录请求参数。
     *
     * @param invocation       AOP方法调用上下文
     * @param serverRequestLog 方法上的ServerRequestLog注解实例
     * @return 填充了请求信息的日志对象
     */
    private RequestInfoLog buildRequestInfoLog(MethodInvocation invocation, ServerRequestLog serverRequestLog) {
        Method method = invocation.getMethod();
        ServerHttpRequest request = findServerHttpRequest(invocation.getArguments());
        RequestInfoLog requestInfoLog = new RequestInfoLog()
                .setCategory(serverRequestLog.value())
                .setUserId(RequestLocalContextHolder.getUserId(String.class))
                .setUserName(RequestLocalContextHolder.getName())
                .setIp(request == null ? "" : ServerRequestUtils.getClientIp(request))
                .setRequestUrl(request == null ? "" : request.getPath().pathWithinApplication().value())
                .setHttpMethod(request == null ? "" : request.getMethod().name())
                .setClassMethod(String.format("%s.%s", method.getDeclaringClass().getName(), method.getName()))
                .setStartTime(LocalDateTime.now())
                .setTenantId(RequestLocalContextHolder.getTenantId())
                .setTraceId(TraceContextUtils.getTraceId());
        if (serverRequestLog.request()) {
            Map<String, Object> parameterMap = AopUtil.getParameterMap(
                    method,
                    invocation.getArguments(),
                    excludedClasses(serverRequestLog.excludeClass(), invocation.getArguments()));
            if (MapUtil.isNotEmpty(parameterMap)) {
                requestInfoLog.setRequestParams(JsonUtils.getJson().toJson(parameterMap));
            }
        }
        return requestInfoLog;
    }

    /**
     * 从方法参数数组中查找{@link ServerHttpRequest}实例。
     * 依次检查参数是否为ServerWebExchange或ServerHttpRequest类型。
     *
     * @param args 方法参数数组
     * @return 找到的ServerHttpRequest实例，未找到则返回null
     */
    private ServerHttpRequest findServerHttpRequest(Object[] args) {
        if (args == null) {
            return null;
        }
        for (Object arg : args) {
            if (arg instanceof ServerWebExchange exchange) {
                return exchange.getRequest();
            }
            if (arg instanceof ServerHttpRequest request) {
                return request;
            }
        }
        return null;
    }

    /**
     * 计算需要从日志记录中排除的参数类型集合。
     * 默认排除ServerWebExchange、ServerHttpRequest、ServerHttpResponse类型，
     * 同时合并注解中配置的排除类和参数中实际存在的Web对象类型。
     *
     * @param configuredExcludes 注解中配置的排除类数组
     * @param args               方法参数数组，用于检测Web对象类型
     * @return 合并后的排除类型数组
     */
    private Class<?>[] excludedClasses(Class<?>[] configuredExcludes, Object[] args) {
        Set<Class<?>> excludes = new LinkedHashSet<>();
        excludes.add(ServerWebExchange.class);
        excludes.add(ServerHttpRequest.class);
        excludes.add(ServerHttpResponse.class);
        if (args != null) {
            Arrays.stream(args)
                    .filter(Objects::nonNull)
                    .filter(arg -> arg instanceof ServerWebExchange
                            || arg instanceof ServerHttpRequest
                            || arg instanceof ServerHttpResponse)
                    .map(Object::getClass)
                    .forEach(excludes::add);
        }
        if (configuredExcludes != null) {
            excludes.addAll(Arrays.asList(configuredExcludes));
        }
        return excludes.toArray(Class<?>[]::new);
    }

    /**
     * 发布成功日志事件，根据注解配置决定是否记录响应结果。
     *
     * @param requestInfoLog   请求信息日志对象
     * @param serverRequestLog ServerRequestLog注解实例
     * @param result           方法返回值
     */
    private void publishSuccess(RequestInfoLog requestInfoLog, ServerRequestLog serverRequestLog, Object result) {
        if (serverRequestLog.response() && ObjectUtils.isNotEmpty(result)) {
            requestInfoLog.setResult(JsonUtils.getJson().toJson(result));
        }
        publishEvent(requestInfoLog);
    }

    /**
     * 发布错误日志事件，记录异常堆栈信息和异常类名。
     *
     * @param requestInfoLog 请求信息日志对象
     * @param e              方法执行过程中抛出的异常
     */
    private void publishError(RequestInfoLog requestInfoLog, Throwable e) {
        requestInfoLog.setErrorMsg(ExceptionUtil.stacktraceToString(e, MAX_LENGTH));
        requestInfoLog.setThrowExceptionClass(e.getClass().getTypeName());
        publishEvent(requestInfoLog);
    }

    /**
     * 发布请求日志事件，计算请求耗时并通过Spring事件机制发布HttpRequestLogEvent。
     *
     * @param requestInfoLog 请求信息日志对象
     */
    private void publishEvent(RequestInfoLog requestInfoLog) {
        LocalDateTime finishTime = LocalDateTime.now();
        requestInfoLog.setFinishTime(finishTime);
        requestInfoLog.setConsumingTime(requestInfoLog.getStartTime().until(finishTime, ChronoUnit.MILLIS));
        SpringContextUtils.publishEvent(new HttpRequestLogEvent(requestInfoLog));
    }
}
