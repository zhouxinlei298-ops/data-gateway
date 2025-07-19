package org.apollo.data.gateway.infrastructure.support;

import org.phoenix.core.base.result.ExceptionErrorCode;
import org.phoenix.core.support.BaseUncheckedException;

/**
 * description: 数据网关请求失败异常
 *
 * @author zhouxinlei
 * @since 2025-06-17 19:14:16
 */
public class DataGatewayResponseException extends BaseUncheckedException {

    public DataGatewayResponseException(String errorMessage) {
        super(ExceptionErrorCode.INTERNAL_SERVER_ERROR.getErrorCode(), errorMessage);
    }

    @Override
    public Throwable fillInStackTrace() {
        return this;
    }

    @Override
    public String toString() {
        return "DataGatewayResponseException [message=" + getMessage() + ", code=" + getErrorCode() + "]";
    }

}
