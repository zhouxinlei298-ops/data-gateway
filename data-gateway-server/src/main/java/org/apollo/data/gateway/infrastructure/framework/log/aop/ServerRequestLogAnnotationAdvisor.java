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
 * Spring AOP Advisor实现，用于将{@link ServerRequestLog}注解与拦截器关联。
 * 通过注解匹配切点（AnnotationMatchingPointcut）自动拦截所有标注了{@link ServerRequestLog}的方法，
 * 并委托给{@link ServerRequestLogInterceptor}执行日志记录逻辑。
 * 同时实现{@link BeanFactoryAware}以支持拦截器中的Bean依赖注入。
 *
 * @author zhouxinlei
 */
public class ServerRequestLogAnnotationAdvisor extends AbstractPointcutAdvisor implements BeanFactoryAware {

    private final Advice advice;

    private final Pointcut pointcut;

    /**
     * 构造函数，创建ServerRequestLog注解Advisor。
     *
     * @param interceptor 请求日志拦截器，作为AOP通知执行实际的日志记录
     * @param order       Advisor的执行顺序，值越小优先级越高
     */
    public ServerRequestLogAnnotationAdvisor(@NonNull ServerRequestLogInterceptor interceptor, int order) {
        this.advice = interceptor;
        this.pointcut = AnnotationMatchingPointcut.forMethodAnnotation(ServerRequestLog.class);
        setOrder(order);
    }

    /**
     * 获取切点定义，匹配所有标注了{@link ServerRequestLog}注解的方法。
     *
     * @return 基于注解匹配的切点
     */
    @Override
    public Pointcut getPointcut() {
        return pointcut;
    }

    /**
     * 获取AOP通知（拦截器），即配置时传入的{@link ServerRequestLogInterceptor}实例。
     *
     * @return 方法拦截器通知
     */
    @Override
    public Advice getAdvice() {
        return advice;
    }

    /**
     * 设置BeanFactory，若拦截器实现了{@link BeanFactoryAware}则向下传递。
     *
     * @param beanFactory Spring Bean工厂
     * @throws BeansException Bean工厂设置异常
     */
    @Override
    public void setBeanFactory(BeanFactory beanFactory) throws BeansException {
        if (this.advice instanceof BeanFactoryAware beanFactoryAware) {
            beanFactoryAware.setBeanFactory(beanFactory);
        }
    }
}
