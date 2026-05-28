package org.apollo.data.gateway.infrastructure.framework.log.aop;

import lombok.NonNull;
import org.aopalliance.aop.Advice;
import org.apollo.data.gateway.infrastructure.framework.log.annotation.ServerRequestLog;
import org.springframework.aop.Pointcut;
import org.springframework.aop.support.AbstractPointcutAdvisor;
import org.springframework.aop.support.annotation.AnnotationMatchingPointcut;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.BeanFactoryAware;

/**
 * AOP advisor for {@link ServerRequestLog}.
 */
public class ServerRequestLogAnnotationAdvisor extends AbstractPointcutAdvisor implements BeanFactoryAware {

    private final Advice advice;

    private final Pointcut pointcut;

    public ServerRequestLogAnnotationAdvisor(@NonNull ServerRequestLogInterceptor interceptor, int order) {
        this.advice = interceptor;
        this.pointcut = AnnotationMatchingPointcut.forMethodAnnotation(ServerRequestLog.class);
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
}
