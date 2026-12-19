package org.apollo.data.gateway.infrastructure.framework.lock;

import com.github.sparkzxl.lock.LockFailureStrategy;

import java.lang.reflect.Method;

/**
 * 管理面配置写并发锁竞争失败策略：统一抛业务可读错误，
 * 避免默认策略向调用方暴露英文异常信息。
 *
 * @author zhouxinlei
 * @since 2026-12-19
 */
public class ManagementLockFailureStrategy implements LockFailureStrategy {

    private static final String LOCK_CONFLICT_MESSAGE = "配置正在被其他操作处理，请稍后重试";

    @Override
    public void onLockFailure(String key, Method method, Object[] arguments) {
        throw new IllegalArgumentException(LOCK_CONFLICT_MESSAGE);
    }
}