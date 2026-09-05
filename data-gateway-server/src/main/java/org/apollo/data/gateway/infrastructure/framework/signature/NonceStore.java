package org.apollo.data.gateway.infrastructure.framework.signature;

import java.time.Duration;

/**
 * nonce 原子存储契约。
 *
 * @author zhouxinlei
 * @since 2026-09-05
 */
public interface NonceStore {

    /**
     * 原子写入 appId + nonce，仅首次请求成功。
     *
     * @param appId 应用ID
     * @param nonce 随机数
     * @param ttl 保留时间
     * @return 是否首次写入
     */
    boolean tryAcquire(String appId, String nonce, Duration ttl);
}
