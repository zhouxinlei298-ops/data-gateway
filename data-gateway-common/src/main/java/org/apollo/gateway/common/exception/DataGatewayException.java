package org.apollo.gateway.common.exception;

import com.github.sparkzxl.core.support.code.ExceptionErrorCode;
import com.github.sparkzxl.core.support.BaseUncheckedException;

/**
 * description: 数据网关异常
 *
 * @author zhouxinlei
 * @since 2025-06-17 19:14:16
 */
public class DataGatewayException extends BaseUncheckedException {

    public DataGatewayException(String errorMessage) {
        super(ExceptionErrorCode.INTERNAL_SERVER_ERROR.getErrorCode(), errorMessage);
    }

    public DataGatewayException(Throwable throwable) {
        super(ExceptionErrorCode.INTERNAL_SERVER_ERROR.getErrorCode(), throwable.getMessage());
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
