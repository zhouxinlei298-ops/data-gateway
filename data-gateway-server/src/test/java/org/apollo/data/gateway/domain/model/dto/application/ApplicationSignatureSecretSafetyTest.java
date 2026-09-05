package org.apollo.data.gateway.domain.model.dto.application;

import org.apollo.data.gateway.domain.model.vo.application.ApplicationSignatureExportVO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationSignatureKeyVO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationSignatureVO;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 应用签名密钥的安全展示契约测试。
 */
class ApplicationSignatureSecretSafetyTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef";

    /**
     * 验证签名密钥不会通过 toString 输出，避免请求日志泄露明文。
     */
    @Test
    void signatureModelsDoNotPrintApplicationSecret() {
        ApplicationSignatureSaveDTO saveDTO = new ApplicationSignatureSaveDTO();
        saveDTO.setAppSecret(SECRET);
        ApplicationSignatureUpdateDTO updateDTO = new ApplicationSignatureUpdateDTO();
        updateDTO.setAppSecret(SECRET);
        ApplicationSignatureVO vo = new ApplicationSignatureVO();
        vo.setAppSecret(SECRET);
        ApplicationSignatureExportVO exportVO = new ApplicationSignatureExportVO();
        exportVO.setAppSecret(SECRET);

        assertThat(saveDTO.toString()).doesNotContain(SECRET);
        assertThat(updateDTO.toString()).doesNotContain(SECRET);
        assertThat(vo.toString()).doesNotContain(SECRET);
        assertThat(exportVO.toString()).doesNotContain(SECRET);
    }

    /**
     * 验证多版本签名密钥对象不会通过 toString 输出真实密钥。
     */
    @Test
    void signatureKeyModelsDoNotPrintSecretKey() {
        ApplicationSignatureKeySaveDTO saveDTO = new ApplicationSignatureKeySaveDTO();
        saveDTO.setSecretKey(SECRET);
        ApplicationSignatureKeyUpdateDTO updateDTO = new ApplicationSignatureKeyUpdateDTO();
        updateDTO.setSecretKey(SECRET);
        ApplicationSignatureKeyVO keyVO = new ApplicationSignatureKeyVO();
        keyVO.setSecretKey(SECRET);

        assertThat(saveDTO.toString()).doesNotContain(SECRET);
        assertThat(updateDTO.toString()).doesNotContain(SECRET);
        assertThat(keyVO.toString()).doesNotContain(SECRET);
    }
}
