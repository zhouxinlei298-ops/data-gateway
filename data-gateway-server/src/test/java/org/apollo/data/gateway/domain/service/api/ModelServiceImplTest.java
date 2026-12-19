package org.apollo.data.gateway.domain.service.api;

import com.github.sparkzxl.core.support.ArgumentException;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import org.apollo.data.gateway.application.service.api.ModelDataScopeRepository;
import org.apollo.data.gateway.application.service.api.ModelScopeRepository;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelUpdateDTO;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ModelDataRepository;
import org.apollo.data.gateway.domain.repository.api.ModelRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTaskNodeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTriggerRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Model;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 模型删除/更新的引用保护（W-04/W-12）与导入默认模式（W-01）行为验证。
 *
 * @author zhouxinlei
 * @since 2026-12-19
 */
class ModelServiceImplTest {

    private ModelServiceImpl newService(ModelRepository modelRepository) {
        return new ModelServiceImpl(
                modelRepository,
                mock(ModelDataRepository.class),
                mock(ModelScopeRepository.class),
                mock(ModelDataScopeRepository.class),
                mock(ApiRepository.class),
                mock(TransformTaskRepository.class),
                mock(WorkflowTaskNodeRepository.class),
                mock(WorkflowTriggerRepository.class));
    }

    private static Model model(Long id, String type, String code) {
        Model model = new Model();
        model.setId(id);
        model.setType(type);
        model.setCode(code);
        model.setName("用户模型");
        return model;
    }

    @Test
    void deleteByIdRejectsReferencedModel() {
        ModelRepository modelRepository = mock(ModelRepository.class);
        ApiRepository apiRepository = mock(ApiRepository.class);
        ModelServiceImpl service = new ModelServiceImpl(
                modelRepository,
                mock(ModelDataRepository.class),
                mock(ModelScopeRepository.class),
                mock(ModelDataScopeRepository.class),
                apiRepository,
                mock(TransformTaskRepository.class),
                mock(WorkflowTaskNodeRepository.class),
                mock(WorkflowTriggerRepository.class));
        when(modelRepository.getById(1L)).thenReturn(model(1L, "user", "user_model"));
        when(apiRepository.count(any())).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteById(1L))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("已被API、转换任务或工作流引用");

        verify(modelRepository, never()).removeById(1L);
    }

    @Test
    void deleteByIdRejectsModelWithData() {
        ModelRepository modelRepository = mock(ModelRepository.class);
        ModelDataRepository modelDataRepository = mock(ModelDataRepository.class);
        ModelServiceImpl service = new ModelServiceImpl(
                modelRepository,
                modelDataRepository,
                mock(ModelScopeRepository.class),
                mock(ModelDataScopeRepository.class),
                mock(ApiRepository.class),
                mock(TransformTaskRepository.class),
                mock(WorkflowTaskNodeRepository.class),
                mock(WorkflowTriggerRepository.class));
        when(modelRepository.getById(1L)).thenReturn(model(1L, "user", "user_model"));
        when(modelDataRepository.count(any())).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteById(1L))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("仍存在数据元");

        verify(modelRepository, never()).removeById(1L);
    }

    @Test
    void deleteByIdAllowsUnreferencedEmptyModel() {
        ModelRepository modelRepository = mock(ModelRepository.class);
        ModelServiceImpl service = newService(modelRepository);
        when(modelRepository.getById(1L)).thenReturn(model(1L, "user", "user_model"));
        when(modelRepository.removeById(1L)).thenReturn(true);

        assertThat(service.deleteById(1L)).isTrue();

        verify(modelRepository).removeById(1L);
    }

    @Test
    void updateByIdRejectsCodeChangeWhenReferenced() {
        ModelRepository modelRepository = mock(ModelRepository.class);
        ModelServiceImpl service = newService(modelRepository);
        when(modelRepository.getById(1L)).thenReturn(model(1L, "user", "user_model"));
        when(modelRepository.count(any())).thenReturn(0L);
        ApiRepository apiRepository = mock(ApiRepository.class);
        ModelServiceImpl referencedService = new ModelServiceImpl(
                modelRepository,
                mock(ModelDataRepository.class),
                mock(ModelScopeRepository.class),
                mock(ModelDataScopeRepository.class),
                apiRepository,
                mock(TransformTaskRepository.class),
                mock(WorkflowTaskNodeRepository.class),
                mock(WorkflowTriggerRepository.class));
        when(apiRepository.count(any())).thenReturn(1L);
        ApiModelUpdateDTO updateDto = new ApiModelUpdateDTO()
                .setId(1L)
                .setType("user")
                .setCode("user_model_v2");

        assertThatThrownBy(() -> referencedService.updateById(updateDto))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("不允许修改应用类型或标准编码");

        verify(modelRepository, never()).update(any(Model.class), any(Wrapper.class));
    }

    @Test
    void updateByIdAllowsCodeChangeWithoutReference() {
        ModelRepository modelRepository = mock(ModelRepository.class);
        ModelServiceImpl service = newService(modelRepository);
        when(modelRepository.getById(1L)).thenReturn(model(1L, "user", "user_model"));
        when(modelRepository.count(any())).thenReturn(0L);
        when(modelRepository.update(any(Model.class), any(Wrapper.class))).thenReturn(true);
        ApiModelUpdateDTO updateDto = new ApiModelUpdateDTO()
                .setId(1L)
                .setType("user")
                .setCode("user_model_v2");

        assertThat(service.updateById(updateDto)).isTrue();

        verify(modelRepository).update(any(Model.class), any(Wrapper.class));
    }

    @Test
    void updateByIdSkipsReferenceCheckWhenTypeCodeUnchanged() {
        ModelRepository modelRepository = mock(ModelRepository.class);
        ApiRepository apiRepository = mock(ApiRepository.class);
        WorkflowTaskNodeRepository workflowTaskNodeRepository = mock(WorkflowTaskNodeRepository.class);
        WorkflowTriggerRepository workflowTriggerRepository = mock(WorkflowTriggerRepository.class);
        TransformTaskRepository transformTaskRepository = mock(TransformTaskRepository.class);
        ModelServiceImpl service = new ModelServiceImpl(
                modelRepository,
                mock(ModelDataRepository.class),
                mock(ModelScopeRepository.class),
                mock(ModelDataScopeRepository.class),
                apiRepository,
                transformTaskRepository,
                workflowTaskNodeRepository,
                workflowTriggerRepository);
        when(modelRepository.getById(1L)).thenReturn(model(1L, "user", "user_model"));
        when(modelRepository.count(any())).thenReturn(0L);
        when(modelRepository.update(any(Model.class), any(Wrapper.class))).thenReturn(true);
        ApiModelUpdateDTO updateDto = new ApiModelUpdateDTO()
                .setId(1L)
                .setType("user")
                .setCode("user_model")
                .setName("新名称");

        assertThat(service.updateById(updateDto)).isTrue();

        verifyNoInteractions(apiRepository, transformTaskRepository, workflowTaskNodeRepository, workflowTriggerRepository);
    }

    @Test
    void importExcelDefaultsToUpdateCoverWhenModeBlank() throws Exception {
        ModelRepository modelRepository = mock(ModelRepository.class);
        ModelScopeRepository modelScopeRepository = mock(ModelScopeRepository.class);
        ModelDataScopeRepository modelDataScopeRepository = mock(ModelDataScopeRepository.class);
        ModelServiceImpl service = new ModelServiceImpl(
                modelRepository,
                mock(ModelDataRepository.class),
                modelScopeRepository,
                modelDataScopeRepository,
                mock(ApiRepository.class),
                mock(TransformTaskRepository.class),
                mock(WorkflowTaskNodeRepository.class),
                mock(WorkflowTriggerRepository.class));
        MockMultipartFile file = new MockMultipartFile(
                "file", "model.json", "application/json", "[]".getBytes(StandardCharsets.UTF_8));

        Integer imported = service.importExcel(file, " ");

        assertThat(imported).isZero();
        // 默认 UPDATE_COVER：不触发全量清理（model/model_data/model_scope/model_data_scope 均不清）
        verify(modelScopeRepository, never()).remove(any(Wrapper.class));
        verify(modelDataScopeRepository, never()).remove(any(Wrapper.class));
        verify(modelRepository, never()).remove(any(Wrapper.class));
    }

    @Test
    void importExcelFullCoverClearsScopeTablesFirst() throws Exception {
        ModelRepository modelRepository = mock(ModelRepository.class);
        ModelDataRepository modelDataRepository = mock(ModelDataRepository.class);
        ModelScopeRepository modelScopeRepository = mock(ModelScopeRepository.class);
        ModelDataScopeRepository modelDataScopeRepository = mock(ModelDataScopeRepository.class);
        ModelServiceImpl service = new ModelServiceImpl(
                modelRepository,
                modelDataRepository,
                modelScopeRepository,
                modelDataScopeRepository,
                mock(ApiRepository.class),
                mock(TransformTaskRepository.class),
                mock(WorkflowTaskNodeRepository.class),
                mock(WorkflowTriggerRepository.class));
        MockMultipartFile file = new MockMultipartFile(
                "file", "model.json", "application/json", "[]".getBytes(StandardCharsets.UTF_8));

        service.importExcel(file, "FULL_COVER");

        // 全量覆盖连带清理租户范围表（W-01）：model_scope 与 model_data_scope 必须被清理
        verify(modelScopeRepository).remove(any(Wrapper.class));
        verify(modelDataScopeRepository).remove(any(Wrapper.class));
        verify(modelDataRepository).remove(any(Wrapper.class));
        verify(modelRepository).remove(any(Wrapper.class));
    }

}
