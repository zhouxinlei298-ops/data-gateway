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
 * WebFlux request log interceptor for methods annotated with {@link ServerRequestLog}.
 */
public class ServerRequestLogInterceptor implements MethodInterceptor {

    private static final int MAX_LENGTH = 65535;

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

    private void publishSuccess(RequestInfoLog requestInfoLog, ServerRequestLog serverRequestLog, Object result) {
        if (serverRequestLog.response() && ObjectUtils.isNotEmpty(result)) {
            requestInfoLog.setResult(JsonUtils.getJson().toJson(result));
        }
        publishEvent(requestInfoLog);
    }

    private void publishError(RequestInfoLog requestInfoLog, Throwable e) {
        requestInfoLog.setErrorMsg(ExceptionUtil.stacktraceToString(e, MAX_LENGTH));
        requestInfoLog.setThrowExceptionClass(e.getClass().getTypeName());
        publishEvent(requestInfoLog);
    }

    private void publishEvent(RequestInfoLog requestInfoLog) {
        LocalDateTime finishTime = LocalDateTime.now();
        requestInfoLog.setFinishTime(finishTime);
        requestInfoLog.setConsumingTime(requestInfoLog.getStartTime().until(finishTime, ChronoUnit.MILLIS));
        SpringContextUtils.publishEvent(new HttpRequestLogEvent(requestInfoLog));
    }
}
