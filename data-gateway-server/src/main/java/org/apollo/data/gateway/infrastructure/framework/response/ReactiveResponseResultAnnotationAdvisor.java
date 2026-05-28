package org.apollo.data.gateway.infrastructure.framework.response;

import com.github.sparkzxl.web.annotation.IgnoreResponseWrap;
import com.github.sparkzxl.web.annotation.ResponseResult;
import lombok.NonNull;
import org.aopalliance.aop.Advice;
import org.springframework.aop.Pointcut;
import org.springframework.aop.support.AbstractPointcutAdvisor;
import org.springframework.aop.support.StaticMethodMatcherPointcut;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.BeanFactoryAware;

import java.lang.reflect.Method;

/**
 * WebFlux response result advisor for {@link ResponseResult}.
 */
public class ReactiveResponseResultAnnotationAdvisor extends AbstractPointcutAdvisor implements BeanFactoryAware {

    private final Advice advice;

    private final Pointcut pointcut = new StaticMethodMatcherPointcut() {
        @Override
        public boolean matches(@NonNull Method method, @NonNull Class<?> targetClass) {
            return shouldWrap(method, targetClass);
        }
    };

    public ReactiveResponseResultAnnotationAdvisor(@NonNull ReactiveResponseResultInterceptor interceptor, int order) {
        this.advice = interceptor;
        setOrder(order);
    }

    @Override
    public Pointcut getPointcut() {
        return pointcut;
    }

    @Override
    public Advice getAdvice() {
        return advice;
    }

    @Override
    public void setBeanFactory(BeanFactory beanFactory) throws BeansException {
        if (this.advice instanceof BeanFactoryAware beanFactoryAware) {
            beanFactoryAware.setBeanFactory(beanFactory);
        }
    }

    private static boolean shouldWrap(Method method, Class<?> targetClass) {
        if (targetClass.isAnnotationPresent(IgnoreResponseWrap.class)
                || method.isAnnotationPresent(IgnoreResponseWrap.class)) {
            return false;
        }
        return targetClass.isAnnotationPresent(ResponseResult.class)
                || method.isAnnotationPresent(ResponseResult.class);
    }
}
