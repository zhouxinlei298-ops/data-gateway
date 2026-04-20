package org.apollo.data.gateway.infrastructure.support;

import com.github.sparkzxl.core.support.code.ExceptionErrorCode;
import com.github.sparkzxl.core.support.BaseUncheckedException;

/**
 * description: 数据请求失败异常
 *
 * @author zhouxinlei
 * @since 2025-06-17 19:14:16
 */
public class DataResponseException extends BaseUncheckedException {

    public DataResponseException(String errorMessage) {
        super(ExceptionErrorCode.INTERNAL_SERVER_ERROR.getErrorCode(), errorMessage);
    }

    @Override
    public Throwable fillInStackTrace() {
        return this;
    }

    @Override
    public String toString() {
        return "DataResponseException [message=" + getMessage() + ", code=" + getErrorCode() + "]";
    }

}
