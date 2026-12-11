package org.apollo.data.gateway.domain.service.task;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.domain.convert.task.TransformTaskConvert;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskDTO;
import org.apollo.data.gateway.domain.model.vo.task.TaskDataMappingExportVO;
import org.apollo.data.gateway.domain.model.vo.task.TaskFieldMappingExportVO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskExportVO;
import org.apollo.data.gateway.domain.repository.mapping.DataMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.mapping.DataMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.web.JsonExportResponseWriter;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 数据转换任务 JSON 配置导出器：按查询条件导出任务及其映射配置。
 *
 * <p>映射配置按 mappingId 集合批量装配后在内存组装，避免逐任务循环查库。</p>
 *
 * <p>响应头与流处理行为由 {@link TransformTaskServiceImpl} 的公开入口保持不变，
 * 本类只承载导出的数据组装与写出。</p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TransformTaskExcelExporter {

    private final TransformTaskRepository transformTaskRepository;
    private final DataMappingRepository dataMappingRepository;
    private final FieldMappingRepository fieldMappingRepository;

    /**
     * 导出任务数据JSON到响应流。
     *
     * @param transformTaskDto 数据转换任务表导出DTO
     * @param response         http response
     */
    public void exportData(TransformTaskDTO transformTaskDto, HttpServletResponse response) throws IOException {
        TransformTask transformTask = TransformTaskConvert.INSTANCE.convertTransformTask(transformTaskDto);
        List<TransformTask> transformTaskList = transformTaskRepository.list(new QueryWrapper<>(transformTask));
        List<TransformTaskExportVO> transformTaskExportVoList = Lists.newArrayList();
        if (CollectionUtils.isNotEmpty(transformTaskList)) {
            // 收集全部映射ID后批量装配，避免逐任务循环查库
            Set<Long> mappingIds = transformTaskList.stream()
                    .flatMap(task -> Stream.of(task.getRequestMappingId(), task.getResponseMappingId()))
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            Map<Long, DataMapping> dataMappingMap = mappingIds.isEmpty() ? Map.of() : dataMappingRepository.listByIds(mappingIds).stream()
                                                                                      .collect(Collectors.toMap(DataMapping::getId, Function.identity(), (k1, k2) -> k2));
            Map<Long, List<FieldMapping>> fieldMappingGroupMap = mappingIds.isEmpty() ? Map.of()
                    : fieldMappingRepository.listByMappingIds(mappingIds).stream()
                      .filter(fieldMapping -> fieldMapping.getMappingId() != null)
                      .collect(Collectors.groupingBy(FieldMapping::getMappingId));
            for (TransformTask task : transformTaskList) {
                TransformTaskExportVO taskExportVo = TransformTaskConvert.INSTANCE.convertTransformTaskExportVo(task);
                Long requestMappingId = task.getRequestMappingId();
                taskExportVo.setRequestDataMapping(toTaskDataMappingExportVo(dataMappingMap.get(requestMappingId)));
                taskExportVo.setRequestFieldMappingList(toTaskFieldMappingExportVoList(fieldMappingGroupMap.get(requestMappingId)));
                Long responseMappingId = task.getResponseMappingId();
                taskExportVo.setResponseDataMapping(toTaskDataMappingExportVo(dataMappingMap.get(responseMappingId)));
                taskExportVo.setResponseFieldMappingList(toTaskFieldMappingExportVoList(fieldMappingGroupMap.get(responseMappingId)));
                transformTaskExportVoList.add(taskExportVo);
            }
        }
        JsonExportResponseWriter.writeJsonAttachment(response, "transform_task_export_config", transformTaskExportVoList);
    }

    private TaskDataMappingExportVO toTaskDataMappingExportVo(DataMapping dataMapping) {
        if (ObjectUtils.isEmpty(dataMapping)) {
            return null;
        }
        TaskDataMappingExportVO exportVo = new TaskDataMappingExportVO();
        exportVo.setModelCode(dataMapping.getModelCode());
        exportVo.setMappingName(dataMapping.getMappingName());
        exportVo.setMappingType(dataMapping.getMappingType());
        exportVo.setStatus(dataMapping.getStatus());
        return exportVo;
    }

    private List<TaskFieldMappingExportVO> toTaskFieldMappingExportVoList(List<FieldMapping> fieldMappingList) {
        if (CollectionUtils.isEmpty(fieldMappingList)) {
            return Lists.newArrayList();
        }
        return fieldMappingList.stream()
                .map(this::toTaskFieldMappingExportVo)
                .collect(Collectors.toList());
    }

    private TaskFieldMappingExportVO toTaskFieldMappingExportVo(FieldMapping fieldMapping) {
        TaskFieldMappingExportVO exportVo = new TaskFieldMappingExportVO();
        exportVo.setSourceFieldPath(fieldPath(fieldMapping.getSourceField()));
        exportVo.setTargetFieldPath(fieldPath(fieldMapping.getTargetField()));
        exportVo.setMappingMode(fieldMapping.getMappingMode());
        exportVo.setStaticValue(fieldMapping.getStaticValue());
        exportVo.setValueMappingId(fieldMapping.getValueMappingId());
        exportVo.setDefaultRuleId(fieldMapping.getDefaultRuleId());
        exportVo.setConditionRuleId(fieldMapping.getConditionRuleId());
        exportVo.setComposeRuleId(fieldMapping.getComposeRuleId());
        exportVo.setTypeConversionRuleId(fieldMapping.getTypeConversionRuleId());
        exportVo.setTransformExpr(fieldMapping.getTransformExpr());
        return exportVo;
    }

    private String fieldPath(ApiRequestField field) {
        return field == null ? null : field.getFieldPath();
    }
}
