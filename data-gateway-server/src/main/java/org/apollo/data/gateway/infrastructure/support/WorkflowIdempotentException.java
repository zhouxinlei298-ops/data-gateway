package org.apollo.data.gateway.infrastructure.support;

import com.github.sparkzxl.core.support.BaseUncheckedException;
import com.github.sparkzxl.core.support.code.ExceptionErrorCode;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowTriggerResult;

/**
 * 工作流短期幂等抢占失败异常。
 *
 * @author zhouxinlei
 * @since 2026-06-22
 */
public class WorkflowIdempotentException extends BaseUncheckedException {

    public WorkflowIdempotentException(String errorMessage) {
        super(ExceptionErrorCode.PARAM_VALID_ERROR.getErrorCode(), errorMessage);
    }

    public static WorkflowIdempotentException duplicate(WorkflowTriggerResult result) {
        String message = String.format(
                "工作流重复请求：模型【%s】，业务编号【%s】，原因=%s",
                defaultString(result.sourceModelName()),
                defaultString(result.businessKeyValue()),
                defaultString(result.duplicateReason()));
        return new WorkflowIdempotentException(message);
    }

    private static String defaultString(String value) {
        return StringUtils.defaultIfBlank(value, "unknown");
    }

    @Override
    public Throwable fillInStackTrace() {
        return this;
    }

    @Override
    public String toString() {
        return "WorkflowIdempotentException [message=" + getMessage() + ", code=" + getErrorCode() + "]";
    }

}
