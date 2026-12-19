package org.apollo.data.gateway.domain.service.task;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apollo.data.gateway.domain.model.dto.task.TaskFieldMappingDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskSaveDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskUpdateDTO;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRequestFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ApiResponseFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ModelRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.mapping.DataMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.MappingRuleRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.enums.ApiRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleConfigParser;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleSkeletonProvider;
import org.apollo.data.gateway.infrastructure.framework.mapping.mode.MappingModePluginRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 转换任务保存/更新链路校验测试。
 *
 * <p>守护 taskId 关联键禁改、业务键查重、跨租户应用拦截、目标入参规则
 * JSON 校验、字段映射归属与 null 元素防御等契约。</p>
 *
 * @author zhouxinlei
 * @since 2026-11-19
 */
@ExtendWith(MockitoExtension.class)
class TransformTaskServiceImplSaveUpdateCheckTest {

    @Mock
    private TransformTaskRepository transformTaskRepository;

    private final DataMappingRepository dataMappingRepository = mock(DataMappingRepository.class);

    private final FieldMappingRepository fieldMappingRepository = mock(FieldMappingRepository.class);

    private final ApiRequestFieldRepository apiRequestFieldRepository = mock(ApiRequestFieldRepository.class);

    private final ApiResponseFieldRepository apiResponseFieldRepository = mock(ApiResponseFieldRepository.class);

    private final ApiRepository apiRepository = mock(ApiRepository.class);

    private final ApplicationRepository applicationRepository = mock(ApplicationRepository.class);

    private final ModelRepository modelRepository = mock(ModelRepository.class);

    private final MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);

    private final MappingRuleConfigParser mappingRuleConfigParser = mock(MappingRuleConfigParser.class);

    private final MappingRuleSkeletonProvider mappingRuleSkeletonProvider = mock(MappingRuleSkeletonProvider.class);

    private final MappingModePluginRegistry mappingModePluginRegistry = mock(MappingModePluginRegistry.class);

    private TransformTaskServiceImpl newService() {
        TransformTaskMutationSupport mutationSupport = new TransformTaskMutationSupport(
                transformTaskRepository, dataMappingRepository, fieldMappingRepository,
                apiRequestFieldRepository, apiRepository, modelRepository, mappingRuleRepository,
                mappingRuleConfigParser, mappingRuleSkeletonProvider, mappingModePluginRegistry);
        return new TransformTaskServiceImpl(transformTaskRepository, dataMappingRepository,
                fieldMappingRepository, mutationSupport,
                new TaskBindingResolver(applicationRepository, mutationSupport),
                new TaskMappingBuilder(apiRequestFieldRepository, apiResponseFieldRepository, mutationSupport),
                mock(TransformTaskExcelImporter.class), mock(TransformTaskExcelExporter.class));
    }

    @BeforeEach
    void initializeMybatisMetadata() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), "task-test"),
                TransformTask.class);
    }

    @BeforeEach
    void setUpTenantContext() {
        RequestLocalContextHolder.setTenantId("tenant-a");
    }

    @AfterEach
    void clearTenantContext() {
        RequestLocalContextHolder.remove();
    }

    private TransformTaskSaveDTO baseSaveDto() {
        return new TransformTaskSaveDTO()
                .setTaskName("订单同步任务")
                .setSourceAppId("source-app")
                .setTargetAppId("target-app")
                .setSourceModelCode("order")
                .setTargetModelCode("delivery")
                .setTargetParamRuleSchema("{}")
                .setRequestTransform(false)
                .setResponseTransform(false)
                .setRequestShouldReEncrypt(false)
                .setResponseShouldReEncrypt(false)
                .setStatus(true)
                .setMaxRetries(0);
    }

    private TransformTaskUpdateDTO baseUpdateDto() {
        return new TransformTaskUpdateDTO()
                .setId(1L)
                .setTaskName("订单同步任务改名")
                .setSourceAppId("source-app")
                .setTargetAppId("target-app")
                .setSourceModelCode("order")
                .setTargetModelCode("delivery")
                .setTargetParamRuleSchema("{}")
                .setRequestTransform(false)
                .setResponseTransform(false)
                .setRequestShouldReEncrypt(false)
                .setResponseShouldReEncrypt(false)
                .setStatus(true)
                .setMaxRetries(0);
    }

    private TransformTask existingTask() {
        return new TransformTask()
                .setId(1L)
                .setTaskId("task-object-id")
                .setSourceAppId("source-app")
                .setSourceModelCode("order")
                .setTargetAppId("target-app")
                .setTargetModelCode("delivery");
    }

    private void mockTaskRuntime() {
        when(applicationRepository.getByAppId("source-app")).thenReturn(new Application()
                .setAppId("source-app").setAppType("SOURCE_APP").setTenantId("tenant-a"));
        when(applicationRepository.getByAppId("target-app")).thenReturn(new Application()
                .setAppId("target-app").setAppType("TARGET_APP").setTenantId("tenant-a"));
        when(apiRepository.getApiByModelCode("source-app", "order")).thenReturn(new Api()
                .setId(10L).setAppId("source-app").setModelCode("order")
                .setApiRole(ApiRoleEnum.SOURCE.getCode()));
        when(apiRepository.getApiByModelCode("target-app", "delivery")).thenReturn(new Api()
                .setId(20L).setAppId("target-app").setModelCode("delivery")
                .setApiRole(ApiRoleEnum.TARGET.getCode()));
        when(modelRepository.getByCode(any(), any())).thenReturn(
                new org.apollo.data.gateway.infrastructure.entity.api.Model()
                        .setCode("order").setName("订单模型"));
    }

    /**
     * 同一源/目标组合的转换任务不允许重复创建，重复会在数据面重复推送下游。
     */
    @Test
    void saveRejectsDuplicateBusinessKey() {
        when(transformTaskRepository.count(any())).thenReturn(1L);

        assertThatThrownBy(() -> newService().save(baseSaveDto()))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("已存在");

        verify(transformTaskRepository, never()).save(any(TransformTask.class));
    }

    /**
     * 目标入参规则必须是合法JSON对象，非法JSON不得落库延迟到生产流量失败。
     */
    @Test
    void saveRejectsInvalidTargetParamRuleSchema() {
        assertThatThrownBy(() -> newService().save(baseSaveDto().setTargetParamRuleSchema("not-json")))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("JSON");
    }

    /**
     * 最大重试次数不允许为负数。
     */
    @Test
    void saveRejectsNegativeMaxRetries() {
        assertThatThrownBy(() -> newService().save(baseSaveDto().setMaxRetries(-1)))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("重试");
    }

    /**
     * 应用归属当前租户校验：跨租户应用绑定必须被拦截。
     */
    @Test
    void saveRejectsCrossTenantApplication() {
        when(transformTaskRepository.count(any())).thenReturn(0L);
        when(applicationRepository.getByAppId("source-app")).thenReturn(new Application()
                .setAppId("source-app").setAppType("SOURCE_APP").setTenantId("tenant-b"));

        assertThatThrownBy(() -> newService().save(baseSaveDto()))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("不属于当前租户");
    }

    /**
     * 字段映射的源字段必须存在且归属源API，跨API字段ID不得挂载。
     */
    @Test
    void saveRejectsForeignSourceFieldOwnership() {
        when(transformTaskRepository.count(any())).thenReturn(0L);
        mockTaskRuntime();
        TaskFieldMappingDTO fieldMapping = new TaskFieldMappingDTO()
                .setMappingMode("SOURCE_VALUE")
                .setSourceFieldId(901L)
                .setTargetFieldId(902L);
        when(apiRequestFieldRepository.list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class)))
                .thenReturn(java.util.List.of());

        assertThatThrownBy(() -> newService().save(baseSaveDto()
                        .setRequestTransform(true)
                        .setRequestFieldMappingList(java.util.List.of(fieldMapping))))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("源字段不属于源API");
    }

    /**
     * 字段映射列表中的null元素必须转为参数错误而不是NPE。
     */
    @Test
    void saveRejectsNullFieldMappingElement() {
        when(transformTaskRepository.count(any())).thenReturn(0L);
        mockTaskRuntime();
        // 模拟Jackson反序列化[null]产生的含null元素的ArrayList
        java.util.List<TaskFieldMappingDTO> fieldMappingList =
                new java.util.ArrayList<>(java.util.Collections.singletonList(null));

        assertThatThrownBy(() -> newService().save(baseSaveDto()
                        .setRequestTransform(true)
                        .setRequestFieldMappingList(fieldMappingList)))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("字段映射不能为空");
    }

    /**
     * taskId是任务实例与日志的全链路关联键，修改接口禁止变更。
     */
    @Test
    void updateRejectsTaskIdChange() {
        when(transformTaskRepository.getById(1L)).thenReturn(existingTask());

        assertThatThrownBy(() -> newService().updateById(baseUpdateDto().setTaskId("task-other")))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("taskId不允许修改");

        verify(transformTaskRepository, never()).update(any(TransformTask.class), any());
    }

    /**
     * 更新为已存在的业务键必须被拦截（排除自身）。
     */
    @Test
    void updateRejectsDuplicateBusinessKey() {
        when(transformTaskRepository.getById(1L)).thenReturn(existingTask());
        when(transformTaskRepository.count(any())).thenReturn(1L);

        assertThatThrownBy(() -> newService().updateById(baseUpdateDto()))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("已存在");
    }

    /**
     * 校验通过后转换出的实体taskId必须为null，UPDATE语句不得触碰task_id列。
     */
    @Test
    void updateClearsTaskIdInUpdateEntity() {
        when(transformTaskRepository.getById(1L)).thenReturn(existingTask());
        when(transformTaskRepository.update(any(TransformTask.class), any())).thenReturn(true);
        mockTaskRuntime();

        boolean updated = newService().updateById(baseUpdateDto());

        assertThat(updated).isTrue();
        org.mockito.ArgumentCaptor<TransformTask> captor =
                org.mockito.ArgumentCaptor.forClass(TransformTask.class);
        verify(transformTaskRepository).update(captor.capture(), any());
        assertThat(captor.getValue().getTaskId()).isNull();
        assertThat(captor.getValue().getTaskName()).isEqualTo("订单同步任务改名");
    }

}
