package org.apollo.data.gateway.infrastructure.entity.workflow;

import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowContextFieldVO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowDefinitionVO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowEdgeVO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowTaskNodeVO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowTriggerVO;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class WorkflowConfigurationPersistenceMetadataTest {

    @Test
    void workflowConfigurationTablesAreGlobalDefinitionsWithoutTenantId() throws IOException {
        String sql = Files.readString(Path.of("../sql/feat-basic-workflow-mysql-ddl.sql"));

        assertNoDeclaredField(WorkflowDefinition.class, "tenantId");
        assertNoDeclaredField(WorkflowTrigger.class, "tenantId");
        assertNoDeclaredField(WorkflowContextField.class, "tenantId");
        assertNoDeclaredField(WorkflowTaskNode.class, "tenantId");
        assertNoDeclaredField(WorkflowEdge.class, "tenantId");
        assertNoDeclaredField(WorkflowDefinitionVO.class, "tenantId");
        assertNoDeclaredField(WorkflowTriggerVO.class, "tenantId");
        assertNoDeclaredField(WorkflowContextFieldVO.class, "tenantId");
        assertNoDeclaredField(WorkflowTaskNodeVO.class, "tenantId");
        assertNoDeclaredField(WorkflowEdgeVO.class, "tenantId");

        assertThat(tableDdl(sql, "sys_workflow_definition")).doesNotContain("tenant_id");
        assertThat(tableDdl(sql, "sys_workflow_trigger")).doesNotContain("tenant_id");
        assertThat(tableDdl(sql, "sys_workflow_context_field")).doesNotContain("tenant_id");
        assertThat(tableDdl(sql, "sys_workflow_task_node")).doesNotContain("tenant_id");
        assertThat(tableDdl(sql, "sys_workflow_edge")).doesNotContain("tenant_id");
    }

    @Test
    void workflowConfigurationTablesAreIgnoredByTenantLineConfiguration() throws IOException {
        String yaml = Files.readString(Path.of("src/main/resources/config/application-mybatis.yaml"));

        assertThat(yaml).contains("- sys_workflow_definition");
        assertThat(yaml).contains("- sys_workflow_trigger");
        assertThat(yaml).contains("- sys_workflow_context_field");
        assertThat(yaml).contains("- sys_workflow_task_node");
        assertThat(yaml).contains("- sys_workflow_edge");
    }

    private static String tableDdl(String sql, String tableName) {
        Pattern pattern = Pattern.compile("(?s)CREATE TABLE IF NOT EXISTS `" + tableName + "` \\(.+?\\) ENGINE");
        Matcher matcher = pattern.matcher(sql);

        assertThat(matcher.find()).isTrue();
        return matcher.group();
    }

    private static void assertNoDeclaredField(Class<?> modelType, String fieldName) {
        assertThat(Arrays.stream(modelType.getDeclaredFields())
                .noneMatch(field -> field.getName().equals(fieldName)))
                .isTrue();
    }

}
