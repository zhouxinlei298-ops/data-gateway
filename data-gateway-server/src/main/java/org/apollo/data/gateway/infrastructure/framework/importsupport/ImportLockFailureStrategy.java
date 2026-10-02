package org.apollo.data.gateway.infrastructure.framework.importsupport;

import com.github.sparkzxl.lock.LockFailureStrategy;

import java.lang.reflect.Method;

/**
 * 管理端配置导入锁竞争失败策略。
 *
 * @author zhouxinlei
 * @since 2026-10-02
 */
public class ImportLockFailureStrategy implements LockFailureStrategy {

    private static final String IMPORT_LOCK_CONFLICT_MESSAGE = "同一租户的配置正在导入，请稍后重试";

    @Override
    public void onLockFailure(String key, Method method, Object[] arguments) {
        throw new IllegalArgumentException(IMPORT_LOCK_CONFLICT_MESSAGE);
    }
}
