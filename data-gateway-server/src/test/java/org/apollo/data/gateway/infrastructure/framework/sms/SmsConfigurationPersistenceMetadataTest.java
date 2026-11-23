package org.apollo.data.gateway.infrastructure.framework.sms;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 短信配置表持久化契约测试。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
class SmsConfigurationPersistenceMetadataTest {

    private static String tableDdl(String sql, String tableName) {
        Pattern pattern = Pattern.compile("(?s)CREATE TABLE IF NOT EXISTS " + tableName + " \\(.+?\\) ENGINE");
        Matcher matcher = pattern.matcher(sql);

        assertThat(matcher.find()).isTrue();
        return matcher.group();
    }

    /**
     * 验证短信配置和模板是全局资源，不携带应用维度；租户关系只由挂载表表达。
     */
    @Test
    void smsConfigurationIsIndependentOfApplicationAndScopedByTenantMount() throws IOException {
        String sql = Files.readString(Path.of("../sql/gateway-full-idempotent-mysql-ddl.sql"));
        String configDdl = tableDdl(sql, "sys_sms_config");
        String templateDdl = tableDdl(sql, "sys_sms_template");
        String tenantMountDdl = tableDdl(sql, "sys_tenant_sms_config");

        assertThat(configDdl).doesNotContainPattern("\\bapp_id\\b").contains("sdk_app_id");
        assertThat(templateDdl).doesNotContainPattern("\\bapp_id\\b").contains("sms_config_id");
        assertThat(tenantMountDdl).doesNotContainPattern("\\bapp_id\\b")
            .contains("tenant_id")
            .contains("sms_config_id");
    }

    /**
     * 验证无租户字段的全局短信表已被租户拦截器忽略。
     */
    @Test
    void globalSmsTablesAreIgnoredByTenantLineConfiguration() throws IOException {
        String yaml = Files.readString(Path.of("src/main/resources/config/application-mybatis.yaml"));

        assertThat(yaml).contains("- sys_sms_config");
        assertThat(yaml).contains("- sys_sms_template");
    }

}
