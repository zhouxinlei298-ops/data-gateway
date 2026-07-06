package org.apollo.data.gateway.infrastructure.framework.response;

import com.github.sparkzxl.core.base.HttpCode;
import com.github.sparkzxl.core.base.result.R;
import org.aopalliance.intercept.MethodInvocation;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

class ReactiveResponseResultInterceptorTest {

    private final ReactiveResponseResultInterceptor interceptor = new ReactiveResponseResultInterceptor();

    private static MethodInvocation invocationReturning(Object returnValue) throws NoSuchMethodException {
        Method method = ReactiveResponseResultInterceptorTest.class.getDeclaredMethod("sampleMethod");
        return new FixedReturnMethodInvocation(method, returnValue);
    }

    private static void sampleMethod() {
    }

    @Test
    void wrapsPlainObjectInSuccessResult() throws Throwable {
        Object result = interceptor.invoke(invocationReturning("payload"));

        assertThat(result).isInstanceOf(R.class);
        R<?> response = (R<?>) result;
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getResult()).isEqualTo("payload");
    }

    @Test
    void keepsExistingResultInstanceUnwrapped() throws Throwable {
        R<String> existing = R.success("already-wrapped");

        Object result = interceptor.invoke(invocationReturning(existing));

        assertThat(result).isSameAs(existing);
    }

    @Test
    void wrapsMonoValueWhenSubscribed() throws Throwable {
        Object result = interceptor.invoke(invocationReturning(Mono.just("payload")));

        assertThat(result).isInstanceOf(Mono.class);
        StepVerifier.create((Mono<?>) result)
                .assertNext(value -> {
                    assertThat(value).isInstanceOf(R.class);
                    R<?> response = (R<?>) value;
                    assertThat(response.isSuccess()).isTrue();
                    assertThat(response.getResult()).isEqualTo("payload");
                })
                .verifyComplete();
    }

    @Test
    void wrapsMonoEmptyAsSuccessWithoutResult() throws Throwable {
        Object result = interceptor.invoke(invocationReturning(Mono.empty()));

        assertThat(result).isInstanceOf(Mono.class);
        StepVerifier.create((Mono<?>) result)
                .assertNext(value -> {
                    assertThat(value).isInstanceOf(R.class);
                    R<?> response = (R<?>) value;
                    assertThat(response.isSuccess()).isTrue();
                    assertThat(response.getResult()).isNull();
                })
                .verifyComplete();
    }

    @Test
    void wrapsFalseBooleanAsFailure() throws Throwable {
        Object result = interceptor.invoke(invocationReturning(Boolean.FALSE));

        assertThat(result).isInstanceOf(R.class);
        R<?> response = (R<?>) result;
        assertThat(response.isSuccess()).isFalse();
        assertThat(response.getCode()).isEqualTo(HttpCode.FAILURE.getCode());
        assertThat(response.getResult()).isEqualTo(Boolean.FALSE);
    }

    private static class FixedReturnMethodInvocation implements MethodInvocation {

        private final Method method;
        private final Object returnValue;

        private FixedReturnMethodInvocation(Method method, Object returnValue) {
            this.method = method;
            this.returnValue = returnValue;
        }

        @Override
        public Method getMethod() {
            return method;
        }

        @Override
        public Object[] getArguments() {
            return new Object[0];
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
