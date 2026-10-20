package org.apollo.gateway.common.exception;

import com.github.sparkzxl.core.support.BaseUncheckedException;

/**
 * V3 请求签名校验异常。
 * <p>
 * 对外错误信息保持模糊，避免泄露密钥、canonical string 或内部校验细节。
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-09-05
 * @see BaseUncheckedException
 */
public class DataGatewaySignatureException extends BaseUncheckedException {

    /**
     * 签名失败原因码，用于内部指标与测试断言。
     *
     * @author zhouxinlei
     * @since 2026-10-20
     * @see DataGatewaySignatureException
     */
    public enum ErrorCode {

        /**
         * 签名 Header 缺失。
         */
        SIGNATURE_MISSING,

        /**
         * 签名、摘要、算法或时间格式无效。
         */
        SIGNATURE_INVALID,

        /**
         * 时间戳超出允许窗口。
         */
        SIGNATURE_EXPIRED,

        /**
         * nonce 已被使用。
         */
        SIGNATURE_REPLAYED,

        /**
         * 请求 body 摘要不匹配。
         */
        BODY_DIGEST_INVALID,

        /**
         * 密钥版本或服务端签名配置无效。
         */
        KEY_INVALID,

        /**
         * nonce 存储或签名依赖不可用。
         */
        SERVICE_UNAVAILABLE

    }

    private final ErrorCode errorCode;

    /**
     * 创建 DataGatewaySignatureException 实例。
     *
     * @param errorCode 业务异常编码
     */
    public DataGatewaySignatureException(ErrorCode errorCode) {
        super(errorCode.name(), "请求签名校验失败");
        this.errorCode = errorCode;
    }

    /**
     * 获取签名校验失败对应的业务错误码。
     *
     * @return 签名校验业务错误码
     */
    public ErrorCode getSignatureErrorCode() {
        return errorCode;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Throwable fillInStackTrace() {
        return this;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String toString() {
        return "DataGatewaySignatureException [errorCode=" + errorCode + "]";
    }

}
