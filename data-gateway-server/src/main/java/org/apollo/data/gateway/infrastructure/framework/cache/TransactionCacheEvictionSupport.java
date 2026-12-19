package org.apollo.data.gateway.infrastructure.framework.cache;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 管理面写路径的「事务提交后缓存失效」统一支撑。
 *
 * <p>背景（审计 ME-7/W-03）：接口子配置与工作流子配置的缓存清理原先在 {@code @Transactional}
 * 事务内执行，清理后、提交前若并发请求命中缓存，会用旧库值回填（TTL 7 天±2h / 路由 12h），
 * 提交后不再有失效动作。统一改为提交后失效：事务同步活跃时注册 {@code afterCommit} 回调，
 * 无事务上下文时立即执行（兼容管理面外的调用方），回调内的清理异常只记日志、不再传播，
 * 避免提交后的缓存维护失败影响主流程返回。</p>
 *
 * @author zhouxinlei
 * @since 2026-12-19
 */
@Slf4j
@Component
public class TransactionCacheEvictionSupport {

    /**
     * 将缓存清理动作注册到当前事务提交后执行。
     *
     * <p>事务回滚时不执行清理（数据未变更，无需失效）；无事务同步时立即执行。
     * 清理动作抛出的异常会被捕获并记错误日志，不影响事务提交后的返回值。</p>
     *
     * @param operation 清理动作描述，用于失败日志定位
     * @param eviction  缓存清理动作
     */
    public void evictAfterCommit(String operation, Runnable eviction) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    runQuietly(operation, eviction);
                }
            });
        } else {
            runQuietly(operation, eviction);
        }
    }

    private void runQuietly(String operation, Runnable eviction) {
        try {
            eviction.run();
        } catch (Exception ex) {
            log.error("提交后缓存清理失败：{}", operation, ex);
        }
    }
}
