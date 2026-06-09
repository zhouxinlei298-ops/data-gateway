package org.apollo.data.gateway.infrastructure.support;

import com.github.sparkzxl.core.support.code.ExceptionErrorCode;
import com.github.sparkzxl.core.support.BaseUncheckedException;

import java.io.Serial;

/**
 * description: 数据RPC请求失败异常
 *
 * @author zhouxinlei
 * @since 2025-06-17 19:14:16
 */
public class RpcResponseException extends BaseUncheckedException {

    @Serial
    private static final long serialVersionUID = 4911437317417833708L;

    public RpcResponseException(String errorMessage) {
        super(ExceptionErrorCode.INTERNAL_SERVER_ERROR.getErrorCode(), errorMessage);
    }

    @Override
    public Throwable fillInStackTrace() {
        return this;
    }

    @Override
    public String toString() {
        return "RpcResponseException [message=" + getMessage() + ", code=" + getErrorCode() + "]";
    }

}
