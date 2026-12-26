package org.apollo.data.gateway.infrastructure.framework.log.aop;

import com.github.sparkzxl.core.spring.SpringContextUtils;
import com.github.sparkzxl.log.entity.RequestInfoLog;
import com.github.sparkzxl.log.event.HttpRequestLogEvent;
import org.aopalliance.intercept.MethodInvocation;
import org.apollo.data.gateway.infrastructure.framework.log.annotation.ServerRequestLog;
import org.apollo.data.gateway.infrastructure.framework.constant.OpenApiPathConstant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationContext;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ServerRpcRequestLogInterceptorTest {

    private final ApplicationContext applicationContext = mock(ApplicationContext.class);
    private final ServerRequestLogInterceptor interceptor = new ServerRequestLogInterceptor();

    @AfterEach
    void tearDown() {
        new SpringContextUtils().setApplicationContext(null);
    }

    @Test
    void monoResultPublishesLogOnlyAfterSubscriptionSuccess() throws Throwable {
        new SpringContextUtils().setApplicationContext(applicationContext);
        ServerHttpRequest request = MockServerHttpRequest.post(OpenApiPathConstant.EXCHANGE_DATA_V1_PATH)
                .remoteAddress(new java.net.InetSocketAddress("127.0.0.1", 12345))
                .build();

        Object result = interceptor.invoke(new FixedInvocation(
                SampleController.class.getDeclaredMethod("monoEndpoint", ServerHttpRequest.class),
                new Object[]{request},
                Mono.just("ok")));

        verify(applicationContext, never()).publishEvent(any());

        StepVerifier.create((Mono<?>) result)
                .assertNext(value -> assertThat(value).isEqualTo("ok"))
                .verifyComplete();

        ArgumentCaptor<Object> eventCaptor = ArgumentCaptor.forClass(Object.class);
        verify(applicationContext).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue()).isInstanceOf(HttpRequestLogEvent.class);
        RequestInfoLog log = (RequestInfoLog) ((HttpRequestLogEvent) eventCaptor.getValue()).getSource();
        assertThat(log.getCategory()).isEqualTo("mono endpoint");
        assertThat(log.getRequestUrl()).isEqualTo(OpenApiPathConstant.EXCHANGE_DATA_V1_PATH);
        assertThat(log.getHttpMethod()).isEqualTo("POST");
        assertThat(log.getErrorMsg()).isNull();
        assertThat(log.getFinishTime()).isNotNull();
        assertThat(log.getConsumingTime()).isNotNull();
    }

    @Test
    void monoResultPublishesErrorLogOnFailure() throws Throwable {
        new SpringContextUtils().setApplicationContext(applicationContext);
        IllegalStateException failure = new IllegalStateException("boom");
        ServerHttpRequest request = MockServerHttpRequest.get(OpenApiPathConstant.EXCHANGE_DATA_V1_PATH).build();

        Object result = interceptor.invoke(new FixedInvocation(
                SampleController.class.getDeclaredMethod("monoEndpoint", ServerHttpRequest.class),
                new Object[]{request},
                Mono.error(failure)));

        StepVerifier.create((Mono<?>) result)
                .expectErrorSatisfies(error -> assertThat(error).isSameAs(failure))
                .verify();

        ArgumentCaptor<Object> eventCaptor = ArgumentCaptor.forClass(Object.class);
        verify(applicationContext).publishEvent(eventCaptor.capture());
        RequestInfoLog log = (RequestInfoLog) ((HttpRequestLogEvent) eventCaptor.getValue()).getSource();
        assertThat(log.getThrowExceptionClass()).isEqualTo(IllegalStateException.class.getTypeName());
        assertThat(log.getErrorMsg()).contains("boom");
    }

    private static class SampleController {

        @ServerRequestLog(value = "mono endpoint")
        public Mono<String> monoEndpoint(ServerHttpRequest request) {
            return Mono.just("unused");
        }
    }

    private static class FixedInvocation implements MethodInvocation {

        private final Method method;
        private final Object[] arguments;
        private final Object returnValue;

        private FixedInvocation(Method method, Object[] arguments, Object returnValue) {
            this.method = method;
            this.arguments = arguments;
            this.returnValue = returnValue;
        }

        @Override
        public Method getMethod() {
            return method;
        }

        @Override
        public Object[] getArguments() {
            return arguments;
        }

        @Override
        public Object proceed() {
            return returnValue;
        }

        @Override
        public Object getThis() {
            return this;
        }

        @Override
        public AccessibleObject getStaticPart() {
            return method;
        }
    }
}
