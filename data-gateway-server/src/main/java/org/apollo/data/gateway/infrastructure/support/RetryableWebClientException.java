package org.apollo.data.gateway.infrastructure.support;

import com.github.sparkzxl.core.support.code.ExceptionErrorCode;
import com.github.sparkzxl.core.support.BaseUncheckedException;

/**
 * description: 数据网关请求失败重试异常
 *
 * @author zhouxinlei
 * @since 2025-06-17 19:14:16
 */
public class RetryableWebClientException extends BaseUncheckedException {

    public RetryableWebClientException(String errorMessage) {
        super(ExceptionErrorCode.INTERNAL_SERVER_ERROR.getErrorCode(), errorMessage);
    }

    @Override
    public Throwable fillInStackTrace() {
        return this;
    }

    @Override
    public String toString() {
        return "RetryableWebClientException [message=" + getMessage() + ", code=" + getErrorCode() + "]";
    }

}
