package org.apollo.data.gateway.infrastructure.support;

import org.phoenix.core.base.result.ExceptionErrorCode;
import org.phoenix.core.support.BaseUncheckedException;

/**
 * description: 数据网关异常
 *
 * @author zhouxinlei
 * @since 2025-06-17 19:14:16
 */
public class DataGatewayException extends BaseUncheckedException {

    public DataGatewayException(String errorMessage) {
        super(ExceptionErrorCode.FAILURE.getErrorCode(), errorMessage);
    }

    public DataGatewayException(String errorMessage, Throwable cause) {
        super(ExceptionErrorCode.FAILURE.getErrorCode(), errorMessage, cause);
    }

    public DataGatewayException(final String format, Object... args) {
        super(ExceptionErrorCode.FAILURE.getErrorCode(), format, args);
    }

    @Override
    public Throwable fillInStackTrace() {
        return this;
    }

    @Override
    public String toString() {
        return "DataGatewayException [message=" + getMessage() + ", code=" + getErrorCode() + "]";
    }

}
