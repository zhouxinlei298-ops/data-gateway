package org.apollo.data.gateway.infrastructure.support;

import lombok.extern.slf4j.Slf4j;
import org.phoenix.core.base.result.R;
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

    @ExceptionHandler(DataGatewayException.class)
    public R<?> handleDataGatewayException(DataGatewayException e) {
        log.error("数据网关异常:{}", e.getErrorMessage());
        return R.failDetail(e.getErrorCode(), e.getErrorMessage());
    }

    @Override
    public int getOrder() {
        return Integer.MIN_VALUE + 10;
    }
}
