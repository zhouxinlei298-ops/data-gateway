package org.apollo.data.gateway.domain.service.task;

import org.apollo.data.gateway.domain.model.dto.task.TaskFieldMappingDTO;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRequestFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ModelRepository;
import org.apollo.data.gateway.domain.repository.mapping.DataMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.MappingRuleRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleConfig;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleConfigParser;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleSkeletonProvider;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleType;
import org.apollo.data.gateway.infrastructure.framework.mapping.mode.MappingModePluginRegistry;
import org.apollo.data.gateway.infrastructure.framework.mapping.skeleton.RuleTemplateBindingContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * TransformTaskMutationSupport 字段映射配置批次预加载单元测试（3-3 ME-5）。
 *
 * @author zhouxinlei
 * @since 2026-12-19
 */
class TransformTaskMutationSupportTest {

    private ApiRequestFieldRepository apiRequestFieldRepository;
    private MappingRuleRepository mappingRuleRepository;
    private MappingRuleConfigParser mappingRuleConfigParser;
    private MappingRuleSkeletonProvider mappingRuleSkeletonProvider;
    private MappingModePluginRegistry mappingModePluginRegistry;
    private TransformTaskMutationSupport mutationSupport;

    @BeforeEach
    void setUp() {
        apiRequestFieldRepository = mock(ApiRequestFieldRepository.class);
        mappingRuleRepository = mock(MappingRuleRepository.class);
        mappingRuleConfigParser = mock(MappingRuleConfigParser.class);
        mappingRuleSkeletonProvider = mock(MappingRuleSkeletonProvider.class);
        // sanitize 走真实插件注册表：将 DTO 的规则 ID 与源/目标字段写入 FieldMapping
        mappingModePluginRegistry = new MappingModePluginRegistry();
        mutationSupport = new TransformTaskMutationSupport(
                mock(TransformTaskRepository.class),
                mock(DataMappingRepository.class),
                mock(FieldMappingRepository.class),
                apiRequestFieldRepository,
                mock(ApiRepository.class),
                mock(ModelRepository.class),
                mappingRuleRepository,
                mappingRuleConfigParser,
                mappingRuleSkeletonProvider,
                mappingModePluginRegistry);
    }

    private TaskFieldMappingDTO sourceValueMapping(Long sourceFieldId, Long defaultRuleId) {
        return new TaskFieldMappingDTO()
                .setMappingMode("SOURCE_VALUE")
                .setSourceFieldId(sourceFieldId)
                .setTargetFieldId(200L)
                .setDefaultRuleId(defaultRuleId);
    }

    private MappingRule mappingRule(Long id) {
        return new MappingRule()
                .setId(id)
                .setRuleType("DEFAULT")
                .setRuleConfig("{\"x\":1}");
    }

    private ApiRequestField requestField(Long id, String fieldPath) {
        return new ApiRequestField().setId(id).setFieldPath(fieldPath);
    }

    private void stubMappingFramework() {
        when(mappingRuleConfigParser.parse(any())).thenReturn(new MappingRuleConfig());
        when(mappingRuleConfigParser.parseRule(any(), any())).thenReturn(new MappingRuleConfig());
        doNothing().when(mappingRuleSkeletonProvider).mergeRuleConfig(any(), any(), any());
        doNothing().when(mappingRuleSkeletonProvider).mergeTemplateRule(any(), any(), any(), any());
        when(mappingRuleSkeletonProvider.requiredTemplateParamNames(any())).thenReturn(List.of());
        when(mappingRuleSkeletonProvider.ruleTypes()).thenReturn(List.of(MappingRuleType.values()));
        when(mappingRuleSkeletonProvider.hasRuleConfig(any(), any())).thenReturn(true);
    }

    @Test
    void preloadFieldMappingConfigLoadsRulesAndSourceFieldsInBatch() {
        TaskFieldMappingDTO first = sourceValueMapping(101L, 5L);
        first.setTypeConversionRuleId(6L);
        TaskFieldMappingDTO second = sourceValueMapping(101L, 5L);
        when(mappingRuleRepository.listByIds(any())).thenReturn(List.of(mappingRule(5L), mappingRule(6L)));
        when(apiRequestFieldRepository.listByIds(any())).thenReturn(List.of(requestField(101L, "order.no")));

        TransformTaskMutationSupport.FieldMappingConfigBatch batch =
                mutationSupport.preloadFieldMappingConfig(List.of(first, second));

        assertThat(batch).isNotNull();
        // 规则与源字段各只做一次批量查询，不得逐条 getById
        verify(mappingRuleRepository, times(1)).listByIds(any());
        verify(apiRequestFieldRepository, times(1)).listByIds(any());
        verify(mappingRuleRepository, never()).getById(any());
        verify(apiRequestFieldRepository, never()).getById(any());
    }

    @Test
    void fillFieldMappingConfigUsesPreloadedBatchWithoutExtraQueries() {
        TaskFieldMappingDTO dto = sourceValueMapping(101L, 5L);
        when(mappingRuleRepository.listByIds(any())).thenReturn(List.of(mappingRule(5L)));
        when(apiRequestFieldRepository.listByIds(any())).thenReturn(List.of(requestField(101L, "order.no")));
        TransformTaskMutationSupport.FieldMappingConfigBatch batch =
                mutationSupport.preloadFieldMappingConfig(List.of(dto));
        stubMappingFramework();
        AtomicReference<RuleTemplateBindingContext> bindingContext = new AtomicReference<>();
        doAnswer(invocation -> {
            bindingContext.set(invocation.getArgument(3));
            return null;
        }).when(mappingRuleSkeletonProvider).mergeTemplateRule(any(), any(), any(), any());

        FieldMapping fieldMapping = new FieldMapping();
        mutationSupport.fillFieldMappingConfig(fieldMapping, dto, batch);

        // 预加载命中后 fill 不得再触发任何单条查询
        verify(mappingRuleRepository, never()).getById(any());
        verify(apiRequestFieldRepository, never()).getById(any());
        assertThat(fieldMapping.getSourceFieldId()).isEqualTo(101L);
        assertThat(fieldMapping.getDefaultRuleId()).isEqualTo(5L);
        // 源字段路径来自预加载缓存，值与逐条查询等价
        assertThat(bindingContext.get().sourceFieldPath()).isEqualTo("order.no");
        // 空规则配置经 NON_NULL 序列化输出为空对象 JSON
        assertThat(fieldMapping.getTransformExpr()).isEqualTo("{}");
    }

    @Test
    void fillFieldMappingConfigFallsBackToRepositoryWhenBatchMisses() {
        // 预加载后规则 9 在数据库不存在：缓存未命中时回退单条查询并保持原异常语义
        TaskFieldMappingDTO dto = sourceValueMapping(101L, 5L);
        dto.setTypeConversionRuleId(9L);
        when(mappingRuleRepository.listByIds(any())).thenReturn(List.of(mappingRule(5L)));
        when(apiRequestFieldRepository.listByIds(any())).thenReturn(List.of(requestField(101L, "order.no")));
        TransformTaskMutationSupport.FieldMappingConfigBatch batch =
                mutationSupport.preloadFieldMappingConfig(List.of(dto));
        stubMappingFramework();
        when(mappingRuleRepository.getById(9L)).thenReturn(null);

        FieldMapping fieldMapping = new FieldMapping();
        assertThatThrownBy(() -> mutationSupport.fillFieldMappingConfig(fieldMapping, dto, batch))
                .hasMessage("映射通用规则不存在");
        verify(mappingRuleRepository).getById(9L);
    }

    @Test
    void fillFieldMappingConfigWithoutBatchQueriesRepositoryDirectly() {
        // 兼容路径：未传入批次缓存时保持原逐条 getById 行为
        TaskFieldMappingDTO dto = sourceValueMapping(101L, 5L);
        when(mappingRuleRepository.getById(5L)).thenReturn(mappingRule(5L));
        when(apiRequestFieldRepository.getById(101L)).thenReturn(requestField(101L, "order.no"));
        stubMappingFramework();

        mutationSupport.fillFieldMappingConfig(new FieldMapping(), dto);

        verify(mappingRuleRepository).getById(5L);
        verify(apiRequestFieldRepository).getById(101L);
        verify(mappingRuleRepository, never()).listByIds(any());
        verify(apiRequestFieldRepository, never()).listByIds(any());
    }

    @Test
    void preloadFieldMappingConfigReturnsEmptyBatchForEmptyList() {
        TransformTaskMutationSupport.FieldMappingConfigBatch batch =
                mutationSupport.preloadFieldMappingConfig(List.of());

        assertThat(batch).isNotNull();
        verify(mappingRuleRepository, never()).listByIds(any());
        verify(apiRequestFieldRepository, never()).listByIds(any());
    }
}
