package org.apollo.data.gateway.infrastructure.framework.resolver.skeleton;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Set;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** 管理端按声明给出的默认值应能生成运行时可消费的结构规则。 */
class SchemaRuleRendererTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private final SchemaRuleSkeletonPluginRegistry registry = new SchemaRuleSkeletonPluginRegistry(List.of(
            new RequestDataSkeletonPlugin(), new ResponseResultSkeletonPlugin(),
            new ResponseDataSkeletonPlugin(), new TargetParamRuleSkeletonPlugin()));
    private final SchemaRuleValidator validator = new SchemaRuleValidator();
    private final SchemaRuleRenderer renderer = new SchemaRuleRenderer(registry, validator);

    @Test
    void rendersEveryDeclaredDefaultAndPassesStructuralValidation() throws Exception {
        assertThat(registry.list()).extracting(item -> item.schemaKind() + "." + item.skeletonType())
                .containsExactly("REQUEST_DATA.WRAP_KEY", "REQUEST_DATA.WHOLE",
                        "RESPONSE_RESULT.STATUS_CODE", "RESPONSE_RESULT.MATCH_VALUE",
                        "RESPONSE_DATA.WHOLE", "RESPONSE_DATA.EXTRACT_FIELD", "TARGET_PARAM_RULE.ENVELOPE_FORWARD");
        for (SchemaRuleSkeletonVO item : registry.list()) {
            var config = new LinkedHashMap<String, Object>();
            item.fields().forEach(field -> config.put(field.name(), field.defaultValue()));
            var result = renderer.render(item.schemaKind(), item.skeletonType(), mapper.writeValueAsString(config));
            validator.validate(item.schemaKind(), result.definition());
            assertThat(result.definition()).doesNotContain(":null");
            assertThat(result.summary()).isNotBlank().doesNotContain("x-role", "datasource");
            assertThat(result.definitionHash()).matches("[0-9a-f]{64}");
        }
    }

    @Test
    void refusesToStartWhenAPluginRequiresAnUnknownRuntimeRole() {
        var unsupported = new ResponseResultSkeletonPlugin() {
            @Override
            public Set<String> roles() {
                return Set.of("unregistered");
            }
        };
        assertThatThrownBy(() -> new SchemaRuleSkeletonPluginRegistry(List.of(
                new RequestDataSkeletonPlugin(), unsupported, new ResponseDataSkeletonPlugin(),
                new TargetParamRuleSkeletonPlugin())))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("RESPONSE_RESULT");
    }
}
