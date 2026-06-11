package org.apollo.data.gateway.interfaces.controller.mapping;

import org.apollo.data.gateway.application.service.mapping.MappingRuleService;
import org.apollo.data.gateway.domain.convert.mapping.MappingRuleConvert;
import org.apollo.data.gateway.domain.service.mapping.MappingRuleServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class MappingRuleCrudStructureTest {

    @Test
    void mappingRuleCrudComponentsExist() {
        assertThat(MappingRuleController.class.getAnnotation(RestController.class)).isNotNull();
        assertThat(MappingRuleController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/admin/mapping-rule");
        assertThat(MappingRuleService.class).isInterface();
        assertThat(MappingRuleServiceImpl.class.getAnnotation(Service.class)).isNotNull();
        assertThat(MappingRuleConvert.INSTANCE).isNotNull();
    }

    @Test
    void mappingRuleControllerExposesCrudEndpoints() {
        assertThat(hasPostMapping("page", "/page")).isTrue();
        assertThat(hasPostMapping("list", "/list")).isTrue();
        assertThat(hasGetMapping("getById", "/getById")).isTrue();
        assertThat(hasPostMapping("save", "/save")).isTrue();
        assertThat(hasPostMapping("update", "/update")).isTrue();
        assertThat(hasDeleteMapping("deleteById", "/delete")).isTrue();
    }

    private static boolean hasPostMapping(String methodName, String path) {
        return Arrays.stream(MappingRuleController.class.getDeclaredMethods())
                .filter(method -> method.getName().equals(methodName))
                .map(method -> method.getAnnotation(PostMapping.class))
                .anyMatch(mapping -> mapping != null && Arrays.asList(mapping.value()).contains(path));
    }

    private static boolean hasGetMapping(String methodName, String path) {
        return Arrays.stream(MappingRuleController.class.getDeclaredMethods())
                .filter(method -> method.getName().equals(methodName))
                .map(method -> method.getAnnotation(GetMapping.class))
                .anyMatch(mapping -> mapping != null && Arrays.asList(mapping.value()).contains(path));
    }

    private static boolean hasDeleteMapping(String methodName, String path) {
        return Arrays.stream(MappingRuleController.class.getDeclaredMethods())
                .filter(method -> method.getName().equals(methodName))
                .map(method -> method.getAnnotation(DeleteMapping.class))
                .anyMatch(mapping -> mapping != null && Arrays.asList(mapping.value()).contains(path));
    }
}
