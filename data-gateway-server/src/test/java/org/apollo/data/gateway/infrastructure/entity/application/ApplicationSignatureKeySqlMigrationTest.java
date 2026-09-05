package org.apollo.data.gateway.infrastructure.entity.application;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 应用签名密钥 SQL 迁移契约测试。
 */
class ApplicationSignatureKeySqlMigrationTest {

    /**
     * 验证密钥表包含租户隔离、版本唯一约束与轮换状态。
     */
    @Test
    void signatureKeyTableSupportsTenantIsolationRotationAndRevocation() throws IOException {
        String ddl = Files.readString(Path.of("../sql/sdk-sign-mysql-ddl.sql"));

        assertThat(ddl).contains("CREATE TABLE sys_application_signature_key");
        assertThat(ddl).contains("tenant_id VARCHAR(64) NOT NULL");
        assertThat(ddl).contains("UNIQUE KEY uk_application_signature_key (tenant_id, app_id, key_version)");
        assertThat(ddl).contains("COMMENT '密钥状态：ACTIVE/ROTATING/REVOKED'");
        assertThat(ddl).contains("status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE'");
        assertThat(ddl).contains("algorithm VARCHAR(64) NOT NULL");
        assertThat(ddl).contains("secret_key VARCHAR(512) NOT NULL");
    }

    /**
     * 验证初始迁移只导入合法 HMAC 密钥，并保留原配置的租户、应用与版本。
     */
    @Test
    void initialMigrationCopiesValidHmacKeysIntoRotationTable() throws IOException {
        String dml = Files.readString(Path.of("../sql/sdk-sign-mysql-dml.sql"));

        assertThat(dml).contains("INSERT IGNORE INTO sys_application_signature_key");
        assertThat(dml).contains("FROM sys_application_signature app_sign");
        assertThat(dml).contains("app_sign.tenant_id");
        assertThat(dml).contains("app_sign.app_id");
        assertThat(dml).contains("COALESCE(app_sign.key_version, 1)");
        assertThat(dml).contains("app_sign.sign_algorithm = 'HMAC-SHA256'");
        assertThat(dml).contains("OCTET_LENGTH(TRIM(app_sign.app_secret)) >= 32");
        assertThat(dml).contains("'ACTIVE'");
        assertThat(dml).contains("'SYMMETRIC'");
    }
}
