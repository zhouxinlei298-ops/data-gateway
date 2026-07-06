package org.apollo.data.gateway.interfaces.controller.mapping;

import org.apollo.data.gateway.application.service.mapping.MappingRuleTemplateService;
import org.apollo.data.gateway.domain.convert.mapping.MappingRuleTemplateConvert;
import org.apollo.data.gateway.domain.service.mapping.MappingRuleTemplateServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class MappingRuleTemplateStructureTest {

    private static boolean hasPostMapping(String methodName, String path) {
        return Arrays.stream(MappingRuleTemplateController.class.getDeclaredMethods())
                .filter(method -> method.getName().equals(methodName))
                .map(method -> method.getAnnotation(PostMapping.class))
                .anyMatch(mapping -> mapping != null && Arrays.asList(mapping.value()).contains(path));
    }

    private static boolean hasGetMapping(String methodName, String path) {
        return Arrays.stream(MappingRuleTemplateController.class.getDeclaredMethods())
                .filter(method -> method.getName().equals(methodName))
                .map(method -> method.getAnnotation(GetMapping.class))
                .anyMatch(mapping -> mapping != null && Arrays.asList(mapping.value()).contains(path));
    }

    @Test
    void mappingRuleTemplateComponentsExist() {
        assertThat(MappingRuleTemplateController.class.getAnnotation(RestController.class)).isNotNull();
        assertThat(MappingRuleTemplateController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/admin/mapping-rule-template");
        assertThat(MappingRuleTemplateService.class).isInterface();
        assertThat(MappingRuleTemplateServiceImpl.class.getAnnotation(Service.class)).isNotNull();
        assertThat(MappingRuleTemplateConvert.INSTANCE).isNotNull();
    }

    @Test
    void mappingRuleTemplateControllerExposesReadEndpoints() {
        assertThat(hasPostMapping("list", "/list")).isTrue();
        assertThat(hasGetMapping("getById", "/getById")).isTrue();
        assertThat(hasGetMapping("getByTemplateCode", "/getByTemplateCode")).isTrue();
        assertThat(hasGetMapping("listSkeletons", "/skeleton/list")).isTrue();
        assertThat(hasGetMapping("listMappingModes", "/mode/list")).isTrue();
        assertThat(hasPostMapping("save", "/save")).isTrue();
        assertThat(hasPostMapping("update", "/update")).isTrue();
        assertThat(hasPostMapping("updateStatus", "/updateStatus")).isTrue();
    }
}
