package org.apollo.data.gateway.infrastructure.support;

import com.github.sparkzxl.core.base.result.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;

/**
 * description: 全局异常处理
 *
 * @author zhouxinlei
 * @since 2022-03-01 15:02:30
 */
@ControllerAdvice
@RestController
@Slf4j
public class GlobalExceptionHandler implements Ordered {

    @ExceptionHandler(RpcResponseException.class)
    public R<?> handleDataGatewayException(RpcResponseException e) {
        return R.failDetail(e.getErrorCode(), e.getErrorMsg());
    }

    @ExceptionHandler(WorkflowIdempotentException.class)
    public R<?> handleDataGatewayException(WorkflowIdempotentException e) {
        return R.failDetail(e.getErrorCode(), e.getErrorMsg());
    }

    @Override
    public int getOrder() {
        return Integer.MIN_VALUE + 10;
    }
}
