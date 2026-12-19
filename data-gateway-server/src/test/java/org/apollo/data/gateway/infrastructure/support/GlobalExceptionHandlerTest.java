package org.apollo.data.gateway.infrastructure.support;

import com.github.sparkzxl.core.base.result.R;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GlobalExceptionHandler 唯一冲突统一业务错误（2-8）单元测试。
 *
 * @author zhouxinlei
 * @since 2026-12-19
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void duplicateKeyExceptionMapsToBusinessError() {
        R<?> result = handler.handleDuplicateKeyException(new DuplicateKeyException("Duplicate entry 'MODEL:TYPE_X' for key 'uk_model_type_code'"));

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).isEqualTo("重复配置");
        assertThat(result.getErrorCode()).isNotBlank();
    }

    @Test
    void dataIntegrityViolationExceptionMapsToSameBusinessError() {
        R<?> result = handler.handleDataIntegrityViolationException(new DataIntegrityViolationException("Cannot delete or update a parent row"));

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).isEqualTo("重复配置");
        assertThat(result.getErrorCode()).isNotBlank();
    }
}