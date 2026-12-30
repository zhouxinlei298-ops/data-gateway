package org.apollo.data.gateway.domain.service.mapping;

import com.github.sparkzxl.core.support.ArgumentException;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.application.EnvironmentVariableRepository;
import org.apollo.data.gateway.domain.repository.mapping.SchemaRuleTemplateRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.application.EnvironmentVariable;
import org.apollo.data.gateway.infrastructure.entity.mapping.SchemaRuleTemplate;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.resolver.skeleton.SchemaRuleValidator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 资源与任务的规则列只能由模板物化：编码变化才重新校验，未变化的引用原样放行。
 */
class SchemaRuleBindingServiceTest {

    private static final String REQUEST_DEFINITION = "{\"type\":\"OBJECT\",\"required\":false,\"description\":\"请求dataInfo结构\",\"properties\":{\"dataInfo\":{\"type\":\"JSON\",\"required\":true,\"description\":\"dataInfo\",\"x-role\":\"request_data\"}}}";
    private static final String RESPONSE_DEFINITION = "{\"type\":\"OBJECT\",\"required\":true,\"description\":\"响应信息模型\",\"properties\":{\"code\":{\"type\":\"NUMBER\",\"required\":true,\"description\":\"响应状态码\",\"x-role\":\"status_code\"},\"message\":{\"type\":\"STRING\",\"required\":false,\"description\":\"响应消息\",\"x-role\":\"status_message\"}}}";
    private static final String TASK_DEFINITION = "{\"type\":\"OBJECT\",\"required\":true,\"description\":\"目标入参请求结构\",\"properties\":{\"cstNo\":{\"type\":\"STRING\",\"required\":true,\"datasource\":\"environment_variable\"},\"platNo\":{\"type\":\"STRING\",\"required\":false,\"datasource\":\"environment_variable\"},\"body\":{\"type\":\"OBJECT\",\"required\":false,\"properties\":{\"param\":{\"type\":\"STRING\",\"required\":true,\"datasource\":\"transform_task\"}}}}}";

    private final SchemaRuleTemplateRepository templates = mock(SchemaRuleTemplateRepository.class);
    private final EnvironmentVariableRepository variables = mock(EnvironmentVariableRepository.class);
    private final ApiRepository apiRepository = mock(ApiRepository.class);
    private final SchemaRuleBindingService service = new SchemaRuleBindingService(templates, variables, apiRepository,
            new SchemaRuleValidator());

    @Test
    void sourceResourceRequiresRequestTemplateAndDropsResponseRules() {
        when(templates.list()).thenReturn(List.of(requestTemplate()));
        Api api = new Api().setApiRole("SOURCE").setRpcType("http").setRequestDataSchema("untrusted")
                .setResponseResultSchema("stale").setResponseResultSchemaTemplateId(45L);
        assertThatThrownBy(() -> service.bindApi(api, null, null, null, null))
                .isInstanceOf(ArgumentException.class).hasMessageContaining("请求结构解析");
        service.bindApi(api, null, "REQUEST_DATA.WRAP_KEY.DATA_INFO", "ignored", "ignored");
        assertThat(api.getRequestDataSchema()).isEqualTo(REQUEST_DEFINITION);
        assertThat(api.getRequestDataSchemaTemplateId()).isEqualTo(11L);
        assertThat(api.getResponseResultSchema()).isNull();
        assertThat(api.getResponseResultSchemaTemplateId()).isNull();
        assertThat(api.getResponseDataSchema()).isNull();
    }

    @Test
    void targetResourceRequiresResponseModelTemplate() {
        when(templates.list()).thenReturn(List.of(requestTemplate(), responseTemplate()));
        Api api = new Api().setApiRole("TARGET").setRpcType("http");
        assertThatThrownBy(() -> service.bindApi(api, null, "REQUEST_DATA.WRAP_KEY.DATA_INFO", null, null))
                .isInstanceOf(ArgumentException.class).hasMessageContaining("响应模型解析");
        service.bindApi(api, null, "REQUEST_DATA.WRAP_KEY.DATA_INFO", "RESPONSE_RESULT.STATUS_CODE.GENERAL", null);
        assertThat(api.getResponseResultSchema()).isEqualTo(RESPONSE_DEFINITION);
        assertThat(api.getResponseResultSchemaTemplateId()).isEqualTo(12L);
        assertThat(api.getResponseDataSchema()).isNull();
    }

    @Test
    void unchangedCodeKeepsMaterializedDefinitionEvenWhenTemplateIsDisabled() {
        SchemaRuleTemplate disabled = requestTemplate().setStatus(false);
        when(templates.list()).thenReturn(List.of(disabled));
        Api existing = new Api().setRequestDataSchemaTemplateId(11L).setRequestDataSchema("materialized");
        Api api = new Api().setApiRole("SOURCE").setRpcType("http");
        service.bindApi(api, existing, "REQUEST_DATA.WRAP_KEY.DATA_INFO", null, null);
        assertThat(api.getRequestDataSchema()).isEqualTo("materialized");
        assertThat(api.getRequestDataSchemaTemplateId()).isEqualTo(11L);
    }

    @Test
    void disabledTemplateIsRejectedWhenCodeChanges() {
        when(templates.list()).thenReturn(List.of(requestTemplate().setStatus(false)));
        Api api = new Api().setApiRole("SOURCE").setRpcType("http");
        assertThatThrownBy(() -> service.bindApi(api, null, "REQUEST_DATA.WRAP_KEY.DATA_INFO", null, null))
                .isInstanceOf(ArgumentException.class).hasMessageContaining("已停用");
    }

    @Test
    void templateLimitedToOtherRoleIsRejected() {
        when(templates.list()).thenReturn(List.of(requestTemplate().setApplicableRoles("TARGET")));
        Api api = new Api().setApiRole("SOURCE").setRpcType("http");
        assertThatThrownBy(() -> service.bindApi(api, null, "REQUEST_DATA.WRAP_KEY.DATA_INFO", null, null))
                .isInstanceOf(ArgumentException.class).hasMessageContaining("不适用于当前资源角色");
    }

    @Test
    void databaseFormResourceSkipsRequiredRules() {
        when(templates.list()).thenReturn(List.of());
        Api api = new Api().setApiRole("TARGET").setRpcType("database");
        service.bindApi(api, null, null, null, null);
        assertThat(api.getRequestDataSchema()).isNull();
        assertThat(api.getResponseResultSchema()).isNull();
    }

    @Test
    void importMatchesEnabledTemplateDefinition() {
        when(templates.list()).thenReturn(List.of(requestTemplate(), responseTemplate()));
        Api api = new Api().setApiRole("TARGET").setRpcType("http")
                .setRequestDataSchema(REQUEST_DEFINITION).setResponseResultSchema(RESPONSE_DEFINITION);
        service.importApi(api, null);
        assertThat(api.getRequestDataSchemaTemplateId()).isEqualTo(11L);
        assertThat(api.getResponseResultSchemaTemplateId()).isEqualTo(12L);
    }

    @Test
    void importPrefersBuiltinTemplateWhenDefinitionsAreEquivalent() {
        SchemaRuleTemplate custom = requestTemplate().setId(21L).setTemplateCode("REQUEST_DATA.WRAP_KEY.CUSTOM")
                .setTemplateName("自定义副本");
        SchemaRuleTemplate builtin = requestTemplate().setId(11L).setBuiltin(true);
        when(templates.list()).thenReturn(List.of(custom, builtin));
        Api api = new Api().setApiRole("SOURCE").setRpcType("http").setRequestDataSchema(REQUEST_DEFINITION);
        service.importApi(api, null);
        assertThat(api.getRequestDataSchemaTemplateId()).isEqualTo(11L);
    }

    @Test
    void importRejectsDefinitionThatNoEnabledTemplateProvides() {
        when(templates.list()).thenReturn(List.of(requestTemplate()));
        Api api = new Api().setApiRole("TARGET").setRpcType("http")
                .setRequestDataSchema(REQUEST_DEFINITION).setResponseResultSchema(RESPONSE_DEFINITION);
        assertThatThrownBy(() -> service.importApi(api, "第3条资源[服务费查询]"))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("第3条资源[服务费查询]")
                .hasMessageContaining("请先在结构规则模板中建立");
    }

    @Test
    void taskSaveNamesTheMissingEnvironmentVariable() {
        when(templates.list()).thenReturn(List.of(taskTemplate()));
        when(apiRepository.getById(7L)).thenReturn(new Api().setRpcType("http"));
        when(variables.listByAppId("APP-1")).thenReturn(List.of(new EnvironmentVariable()
                .setVariableKey("cstNo").setStatus(true)));
        TransformTask task = new TransformTask().setTargetApiId(7L).setTargetAppId("APP-1");
        assertThatThrownBy(() -> service.bindTask(task, null, "TARGET_PARAM_RULE.ENVELOPE_FORWARD.INTEGRATED"))
                .isInstanceOf(ArgumentException.class).hasMessageContaining("platNo");
    }

    @Test
    void taskSaveMaterializesTemplateAndKeepsSourceWhenUnchanged() {
        when(templates.list()).thenReturn(List.of(taskTemplate()));
        when(apiRepository.getById(7L)).thenReturn(new Api().setRpcType("http"));
        when(variables.listByAppId(any())).thenReturn(List.of(new EnvironmentVariable()
                .setVariableKey("cstNo").setStatus(true), new EnvironmentVariable().setVariableKey("platNo").setStatus(true)));
        TransformTask task = new TransformTask().setTargetApiId(7L).setTargetAppId("APP-1");
        service.bindTask(task, null, "TARGET_PARAM_RULE.ENVELOPE_FORWARD.INTEGRATED");
        assertThat(task.getTargetParamRuleSchema()).isEqualTo(TASK_DEFINITION);
        assertThat(task.getTargetParamRuleTemplateId()).isEqualTo(13L);
        TransformTask unchanged = new TransformTask().setTargetApiId(7L).setTargetAppId("APP-1");
        TransformTask existing = new TransformTask().setTargetParamRuleTemplateId(13L)
                .setTargetParamRuleSchema("materialized");
        service.bindTask(unchanged, existing, "TARGET_PARAM_RULE.ENVELOPE_FORWARD.INTEGRATED");
        assertThat(unchanged.getTargetParamRuleSchema()).isEqualTo("materialized");
    }

    private SchemaRuleTemplate requestTemplate() {
        return new SchemaRuleTemplate().setId(11L).setTemplateCode("REQUEST_DATA.WRAP_KEY.DATA_INFO")
                .setTemplateName("请求 dataInfo 结构").setSchemaKind("REQUEST_DATA").setStatus(true)
                .setDefinition(REQUEST_DEFINITION);
    }

    private SchemaRuleTemplate responseTemplate() {
        return new SchemaRuleTemplate().setId(12L).setTemplateCode("RESPONSE_RESULT.STATUS_CODE.GENERAL")
                .setTemplateName("通用响应信息模型").setSchemaKind("RESPONSE_RESULT").setStatus(true)
                .setApplicableRoles("TARGET").setDefinition(RESPONSE_DEFINITION);
    }

    private SchemaRuleTemplate taskTemplate() {
        return new SchemaRuleTemplate().setId(13L).setTemplateCode("TARGET_PARAM_RULE.ENVELOPE_FORWARD.INTEGRATED")
                .setTemplateName("目标入参请求结构-一体化").setSchemaKind("TARGET_PARAM_RULE").setStatus(true)
                .setDefinition(TASK_DEFINITION);
    }
}
