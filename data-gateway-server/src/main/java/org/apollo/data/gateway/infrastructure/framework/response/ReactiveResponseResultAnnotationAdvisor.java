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
 * Reactive 环境下基于 {@link ResponseResult} 注解的 AOP 切面顾问
 * <p>
 * 匹配标注了 {@code @ResponseResult} 的类或方法（排除标注了 {@code @IgnoreResponseWrap} 的），
 * 通过 {@link ReactiveResponseResultInterceptor} 对返回值进行自动包装。
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-10
 */
public class ReactiveResponseResultAnnotationAdvisor extends AbstractPointcutAdvisor implements BeanFactoryAware {

    /**
     * 拦截器通知，负责实际的返回值包装逻辑
     */
    private final Advice advice;

    private final Pointcut pointcut = new StaticMethodMatcherPointcut() {
        @Override
        public boolean matches(@NonNull Method method, @NonNull Class<?> targetClass) {
            return shouldWrap(method, targetClass);
        }
    };

    /**
     * 构造切面顾问
     *
     * @param interceptor 响应结果拦截器
     * @param order       切面优先级，数值越小优先级越高
     */
    public ReactiveResponseResultAnnotationAdvisor(@NonNull ReactiveResponseResultInterceptor interceptor, int order) {
        this.advice = interceptor;
        setOrder(order);
    }

    private static boolean shouldWrap(Method method, Class<?> targetClass) {
        if (targetClass.isAnnotationPresent(IgnoreResponseWrap.class)
                || method.isAnnotationPresent(IgnoreResponseWrap.class)) {
            return false;
        }
        return targetClass.isAnnotationPresent(ResponseResult.class)
                || method.isAnnotationPresent(ResponseResult.class);
    }

    /**
     * 获取切点
     *
     * @return 静态方法匹配切点，匹配标注了 {@code @ResponseResult} 的类或方法
     */
    @Override
    public Pointcut getPointcut() {
        return pointcut;
    }

    /**
     * 获取通知（拦截器）
     *
     * @return 响应结果拦截器实例
     */
    @Override
    public Advice getAdvice() {
        return advice;
    }

    /**
     * 感知 BeanFactory，传递给实现了 {@link BeanFactoryAware} 的拦截器
     *
     * @param beanFactory Spring Bean 工厂
     * @throws BeansException Bean 工厂异常
     */
    @Override
    public void setBeanFactory(BeanFactory beanFactory) throws BeansException {
        if (this.advice instanceof BeanFactoryAware beanFactoryAware) {
            beanFactoryAware.setBeanFactory(beanFactory);
        }
    }
}
