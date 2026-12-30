package org.apollo.data.gateway.domain.service.mapping;

import com.github.sparkzxl.core.support.ArgumentException;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleSwitchDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleTemplatePreviewDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleTemplateSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleTemplateUpdateDTO;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.mapping.SchemaRuleTemplateRepository;
import org.apollo.data.gateway.infrastructure.entity.mapping.SchemaRuleTemplate;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleKindEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleSkeletonTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.skeleton.SchemaRuleRenderer;
import org.apollo.data.gateway.infrastructure.framework.resolver.skeleton.SchemaRuleSkeletonPluginRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 模板生命周期约束：内置与被依赖的模板不能改定义、不能停用，变更只能走切换引用。
 */
class SchemaRuleTemplateServiceImplTest {

    private final SchemaRuleTemplateRepository repository = mock(SchemaRuleTemplateRepository.class);
    private final SchemaRuleRenderer renderer = mock(SchemaRuleRenderer.class);
    private final SchemaRuleSkeletonPluginRegistry registry = mock(SchemaRuleSkeletonPluginRegistry.class);
    private final SchemaRuleBindingService binding = mock(SchemaRuleBindingService.class);
    private final ApiRepository apiRepository = mock(ApiRepository.class);
    private final SchemaRuleTemplateServiceImpl service =
            new SchemaRuleTemplateServiceImpl(repository, renderer, registry, binding, apiRepository);

    @Test
    void builtinTemplateCannotBeModified() {
        when(repository.getById(1L)).thenReturn(template(1L, "REQUEST_DATA.WHOLE.JSON", true));
        assertThatThrownBy(() -> service.updateById(updateDto(1L, "REQUEST_DATA.WHOLE.JSON", "改名")))
                .isInstanceOf(ArgumentException.class).hasMessageContaining("内置模板不可修改");
    }

    @Test
    void referencedTemplateCannotChangeDefinition() {
        when(repository.getById(2L)).thenReturn(template(2L, "REQUEST_DATA.WHOLE.CUSTOM", false));
        when(repository.countReferences(2L)).thenReturn(104L);
        SchemaRuleTemplateUpdateDTO dto = updateDto(2L, "REQUEST_DATA.WHOLE.CUSTOM", "自定义");
        dto.setSkeletonConfig("{\"dataType\":\"JSON_ARRAY\"}");
        assertThatThrownBy(() -> service.updateById(dto))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("104")
                .hasMessageContaining("切换引用");
        verify(repository, never()).updateById(any());
    }

    @Test
    void referencedTemplateAllowsNameAndRemarkChanges() {
        when(repository.getById(2L)).thenReturn(template(2L, "REQUEST_DATA.WHOLE.CUSTOM", false));
        when(repository.countReferences(2L)).thenReturn(3L);
        when(repository.count(any())).thenReturn(0L);
        service.updateById(updateDto(2L, "REQUEST_DATA.WHOLE.CUSTOM", "新名称"));
        verify(repository).updateById(any());
        verify(renderer, never()).render(any(), any(), anyString());
    }

    @Test
    void referencedTemplateCannotChangeApplicableScopeOrStatus() {
        when(repository.getById(2L)).thenReturn(template(2L, "REQUEST_DATA.WHOLE.CUSTOM", false)
                .setApplicableRoles("SOURCE").setStatus(true));
        when(repository.countReferences(2L)).thenReturn(3L);
        SchemaRuleTemplateUpdateDTO scopeChanged = updateDto(2L, "REQUEST_DATA.WHOLE.CUSTOM", "自定义");
        scopeChanged.setApplicableRoles("TARGET");
        assertThatThrownBy(() -> service.updateById(scopeChanged))
                .isInstanceOf(ArgumentException.class).hasMessageContaining("不能修改定义或停用");
        SchemaRuleTemplateUpdateDTO statusChanged = updateDto(2L, "REQUEST_DATA.WHOLE.CUSTOM", "自定义");
        statusChanged.setStatus(false);
        assertThatThrownBy(() -> service.updateById(statusChanged))
                .isInstanceOf(ArgumentException.class).hasMessageContaining("不能修改定义或停用");
        verify(repository, never()).updateById(any());
    }

    @Test
    void referencedTemplateCannotBeDisabled() {
        when(repository.getById(2L)).thenReturn(template(2L, "REQUEST_DATA.WHOLE.CUSTOM", false));
        when(repository.countReferences(2L)).thenReturn(12L);
        assertThatThrownBy(() -> service.updateStatus(2L, false))
                .isInstanceOf(ArgumentException.class).hasMessageContaining("12");
    }

    @Test
    void unreferencedTemplateCanBeDisabled() {
        when(repository.getById(3L)).thenReturn(template(3L, "REQUEST_DATA.WHOLE.CUSTOM", false));
        when(repository.countReferences(3L)).thenReturn(0L);
        service.updateStatus(3L, false);
        verify(repository).updateById(any());
    }

    @Test
    void templateCodeMustUseThreeUpperCaseSegments() {
        SchemaRuleTemplateSaveDTO dto = saveDto("request-data.custom", "名称");
        assertThatThrownBy(() -> service.save(dto))
                .isInstanceOf(ArgumentException.class).hasMessageContaining("三段");
    }

    @Test
    void duplicateNameIsRejected() {
        when(repository.count(any())).thenReturn(1L);
        assertThatThrownBy(() -> service.save(saveDto("REQUEST_DATA.WHOLE.CUSTOM", "重复名称")))
                .isInstanceOf(ArgumentException.class).hasMessageContaining("已存在");
    }

    @Test
    void previewReportsOccupiedCodeWithoutRendering() {
        when(repository.count(any())).thenReturn(1L);
        var preview = service.preview(new SchemaRuleTemplatePreviewDTO()
                .setTemplateCode("REQUEST_DATA.WHOLE.JSON").setTemplateName("名称").setCheckOnly(true));
        assertThat(preview.valid()).isFalse();
        assertThat(preview.message()).contains("已存在");
        verify(renderer, never()).render(any(), any(), anyString());
    }

    @Test
    void switchRejectsTemplateOfAnotherKind() {
        when(repository.getOne(any())).thenReturn(template(1L, "REQUEST_DATA.WHOLE.JSON", true),
                template(2L, "RESPONSE_DATA.WHOLE.JSON", true));
        assertThatThrownBy(() -> service.switchPreview(switchDto("REQUEST_DATA.WHOLE.JSON",
                "RESPONSE_DATA.WHOLE.JSON")))
                .isInstanceOf(ArgumentException.class).hasMessageContaining("同一结构规则种类");
    }

    @Test
    void switchRejectsDisabledTarget() {
        when(repository.getOne(any())).thenReturn(template(1L, "REQUEST_DATA.WHOLE.JSON", true),
                template(2L, "REQUEST_DATA.WHOLE.CUSTOM", false));
        assertThatThrownBy(() -> service.switchPreview(switchDto("REQUEST_DATA.WHOLE.JSON",
                "REQUEST_DATA.WHOLE.CUSTOM")))
                .isInstanceOf(ArgumentException.class).hasMessageContaining("已停用");
    }

    @Test
    void switchRejectsSameTemplate() {
        when(repository.getOne(any())).thenReturn(template(1L, "REQUEST_DATA.WHOLE.JSON", true));
        assertThatThrownBy(() -> service.switchPreview(switchDto("REQUEST_DATA.WHOLE.JSON",
                "REQUEST_DATA.WHOLE.JSON")))
                .isInstanceOf(ArgumentException.class).hasMessageContaining("不能是源模板本身");
    }

    @Test
    void switchRematerializesReferencedResourcesAndTasks() {
        SchemaRuleTemplate source = template(1L, "TARGET_PARAM_RULE.ENVELOPE_FORWARD.STANDARD", true);
        SchemaRuleTemplate target = template(2L, "TARGET_PARAM_RULE.ENVELOPE_FORWARD.INTEGRATED", true);
        when(repository.getOne(any())).thenReturn(source, target);
        when(repository.listTaskReferences(1L)).thenReturn(List.of(Map.of("id", "9", "tenantId", "t1",
                "targetAppId", "APP-1")));
        when(repository.listApiReferences(1L)).thenReturn(List.of());
        when(repository.listEnabledVariableKeys("t1", "APP-1")).thenReturn(List.of("cstNo"));
        assertThat(service.switchReferences(switchDto(source.getTemplateCode(), target.getTemplateCode()))).isTrue();
        verify(repository).switchTaskReferences(1L, 2L, target.getDefinition());
        verify(binding).assertEnvironmentVariableKeys(any(), eq(target.getDefinition()), any());
    }

    private SchemaRuleTemplate template(Long id, String code, boolean enabled) {
        String kind = code.split("\\.")[0];
        String type = code.split("\\.")[1];
        return new SchemaRuleTemplate().setId(id).setTemplateCode(code).setTemplateName("模板" + id)
                .setSchemaKind(kind).setSkeletonType(type).setStatus(enabled).setBuiltin(id == 1L)
                .setVersion(1).setSkeletonConfig("{\"dataType\":\"JSON\"}").setDefinition("{\"type\":\"OBJECT\"}")
                .setDefinitionHash("hash-" + id);
    }

    private SchemaRuleTemplateSaveDTO saveDto(String code, String name) {
        return new SchemaRuleTemplateSaveDTO().setTemplateCode(code).setTemplateName(name)
                .setSchemaKind("REQUEST_DATA").setSkeletonType("WHOLE").setSkeletonConfig("{\"dataType\":\"JSON\"}");
    }

    private SchemaRuleTemplateUpdateDTO updateDto(Long id, String code, String name) {
        return new SchemaRuleTemplateUpdateDTO().setId(id).setTemplateCode(code).setTemplateName(name)
                .setSchemaKind("REQUEST_DATA").setSkeletonType("WHOLE").setSkeletonConfig("{\"dataType\":\"JSON\"}");
    }

    private SchemaRuleSwitchDTO switchDto(String source, String target) {
        return new SchemaRuleSwitchDTO().setSourceTemplateCode(source).setTargetTemplateCode(target);
    }
}
