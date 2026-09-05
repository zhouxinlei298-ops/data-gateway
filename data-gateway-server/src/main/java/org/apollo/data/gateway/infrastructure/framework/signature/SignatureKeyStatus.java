package org.apollo.data.gateway.infrastructure.framework.signature;

/**
 * 应用签名密钥状态。
 * <p>ACTIVE 表示当前发送与验签密钥；ROTATING 仅在重叠窗口内参与验签；REVOKED 立即失效。</p>
 *
 * @author zhouxinlei
 * @since 2026-09-05
 */
public enum SignatureKeyStatus {

    /**
     * 当前活跃密钥。
     */
    ACTIVE,

    /**
     * 轮换重叠窗口内的旧密钥。
     */
    ROTATING,

    /**
     * 已撤销密钥。
     */
    REVOKED
}
