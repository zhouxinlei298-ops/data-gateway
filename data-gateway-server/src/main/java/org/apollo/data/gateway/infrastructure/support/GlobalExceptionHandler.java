package org.apollo.data.gateway.infrastructure.support;

import com.github.sparkzxl.core.base.result.R;
import com.github.sparkzxl.core.support.code.ExceptionErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.apollo.gateway.common.exception.DataGatewaySignatureException;
import org.springframework.core.Ordered;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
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

    /**
     * 签名失败对外只返回稳定模糊信息，避免暴露内部校验分支。
     */
    @ExceptionHandler(DataGatewaySignatureException.class)
    public R<?> handleDataGatewaySignatureException(DataGatewaySignatureException e) {
        return R.failDetail(e.getErrorCode(), e.getErrorMsg());
    }

    /**
     * 唯一索引冲突统一转业务错误「重复配置」：管理面模型/请求字段/响应字段/工作流版本的
     * 唯一索引由数据库兜底防重（2-8），应用层 count 校验与写入之间的竞态漏网时，
     * 不把 DuplicateKeyException 原始 500 透出给调用方。Spring 会优先匹配本处理器而非父类。
     */
    @ExceptionHandler(DuplicateKeyException.class)
    public R<?> handleDuplicateKeyException(DuplicateKeyException e) {
        log.warn("数据库唯一索引冲突，按业务错误「重复配置」返回", e);
        return R.failDetail(ExceptionErrorCode.PARAM_VALID_ERROR.getErrorCode(), "重复配置");
    }

    /**
     * 其余数据完整性违例（外键/非空约束等）同样避免原始异常直接透出，
     * 与唯一冲突保持同一业务口径「重复配置」。
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public R<?> handleDataIntegrityViolationException(DataIntegrityViolationException e) {
        log.warn("数据完整性违例，按业务错误「重复配置」返回", e);
        return R.failDetail(ExceptionErrorCode.PARAM_VALID_ERROR.getErrorCode(), "重复配置");
    }

    @Override
    public int getOrder() {
        return Integer.MIN_VALUE + 10;
    }
}
