package org.apollo.data.gateway.domain.service.task;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskDTO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskExportVO;
import org.apollo.data.gateway.domain.repository.mapping.DataMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.mapping.DataMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpHeaders;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link TransformTaskExcelExporter} 批量装配后的行为守护：
 * 映射配置与字段映射各批量查询一次（消除逐任务循环查库），导出内容含装配后的字段路径。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TransformTaskExcelExporterTest {

    @Mock
    private TransformTaskRepository transformTaskRepository;
    @Mock
    private DataMappingRepository dataMappingRepository;
    @Mock
    private FieldMappingRepository fieldMappingRepository;
    @Mock
    private HttpServletResponse response;
    @Mock
    private ServletOutputStream servletOutputStream;

    private TransformTaskExcelExporter exporter;
    private final ByteArrayOutputStream captured = new ByteArrayOutputStream();

    @BeforeEach
    void setUp() throws IOException {
        exporter = new TransformTaskExcelExporter(transformTaskRepository, dataMappingRepository, fieldMappingRepository);
        doAnswer(invocation -> {
            byte[] buffer = invocation.getArgument(0);
            int offset = invocation.getArgument(1);
            int length = invocation.getArgument(2);
            captured.write(buffer, offset, length);
            return null;
        }).when(servletOutputStream).write(any(byte[].class), anyInt(), anyInt());
        when(response.getOutputStream()).thenReturn(servletOutputStream);
    }

    private List<TransformTask> twoTasks() {
        TransformTask task1 = new TransformTask();
        task1.setTaskName("任务一");
        task1.setRequestMappingId(101L);
        task1.setResponseMappingId(201L);
        TransformTask task2 = new TransformTask();
        task2.setTaskName("任务二");
        task2.setRequestMappingId(102L);
        task2.setResponseMappingId(null);
        return List.of(task1, task2);
    }

    private void stubBatchData() {
        when(transformTaskRepository.list(any(Wrapper.class))).thenReturn(twoTasks());
        when(dataMappingRepository.listByIds(anyCollection())).thenReturn(List.of(
                new DataMapping().setId(101L).setMappingName("请求映射"),
                new DataMapping().setId(102L).setMappingName("请求映射二"),
                new DataMapping().setId(201L).setMappingName("响应映射")));
        ApiRequestField sourceField = new ApiRequestField().setFieldPath("/a/b");
        ApiRequestField targetField = new ApiRequestField().setFieldPath("/x/y");
        FieldMapping fieldMapping101 = new FieldMapping()
                .setId(1L).setMappingId(101L)
                .setSourceFieldId(11L).setTargetFieldId(12L)
                .setSourceField(sourceField).setTargetField(targetField);
        when(fieldMappingRepository.listByMappingIds(anyCollection())).thenReturn(List.of(fieldMapping101));
    }

    @Test
    void mappingsAreBatchLoadedOnceInsteadOfPerTask() throws IOException {
        stubBatchData();

        exporter.exportData(new TransformTaskDTO(), response);

        verify(dataMappingRepository, times(1)).listByIds(anyCollection());
        verify(fieldMappingRepository, times(1)).listByMappingIds(anyCollection());
        // 原逐任务循环查库已消除
        verify(dataMappingRepository, never()).getById(any());
        verify(fieldMappingRepository, never()).listByMappingId(any());
    }

    @Test
    void exportedJsonContainsAssembledFieldPaths() throws IOException {
        stubBatchData();

        exporter.exportData(new TransformTaskDTO(), response);

        String json = captured.toString(StandardCharsets.UTF_8);
        assertThat(json).contains("/a/b").contains("/x/y").contains("任务一").contains("任务二");
    }

    @Test
    void responseHeadersAreConfiguredForAttachment() throws IOException {
        stubBatchData();

        exporter.exportData(new TransformTaskDTO(), response);

        verify(response).setHeader(org.mockito.ArgumentMatchers.eq(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION),
                org.mockito.ArgumentMatchers.contains("transform_task_export_config"));
        assertThat(captured.size()).isGreaterThan(0);
    }

    @Test
    void emptyTaskListStillWritesEmptyJsonArray() throws IOException {
        when(transformTaskRepository.list(any(Wrapper.class))).thenReturn(List.of());

        exporter.exportData(new TransformTaskDTO(), response);

        String json = captured.toString(StandardCharsets.UTF_8);
        assertThat(json).contains("[").doesNotContain("任务一");
        verify(dataMappingRepository, never()).listByIds(anyCollection());
        verify(fieldMappingRepository, never()).listByMappingIds(anyCollection());
    }
}
