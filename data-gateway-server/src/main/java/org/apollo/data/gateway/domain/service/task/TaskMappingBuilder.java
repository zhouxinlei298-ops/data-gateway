package org.apollo.data.gateway.domain.service.task;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.domain.model.dto.task.TaskFieldMappingDTO;
import org.apollo.data.gateway.domain.repository.api.ApiRequestFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ApiResponseFieldRepository;
import org.apollo.data.gateway.domain.service.task.TaskBindingResolver.TaskBindingContext;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
import org.apollo.data.gateway.infrastructure.entity.mapping.DataMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.enums.MappingTypeEnum;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 转换任务的字段映射构建组件（审计 R-02）：按请求/响应转换开关构建数据映射与字段映射列表。
 *
 * <p>承载 {@link TransformTaskServiceImpl#save} 与 {@code #updateById} 逐字搬移的公共映射段，
 * 不引入新的行为：映射名称/类型构造、唯一性校验、源/目标字段归属校验、
 * ME-5 批次预加载与 FieldMapping 级配置填充均与原实现一致。</p>
 *
 * @author zhouxinlei
 * @since 2026-12-19
 */
@Component
@RequiredArgsConstructor
public class TaskMappingBuilder {

    private final ApiRequestFieldRepository apiRequestFieldRepository;
    private final ApiResponseFieldRepository apiResponseFieldRepository;
    private final TransformTaskMutationSupport mutationSupport;

    /**
     * 按任务的请求/响应转换开关构建数据映射与字段映射列表，并回填任务的映射配置ID。
     *
     * @param transformTask             任务实体（回填 requestMappingId / responseMappingId）
     * @param binding                   绑定解析产物（源/目标 API 与模型）
     * @param requestFieldMappingList   请求字段映射DTO列表
     * @param responseFieldMappingList  响应字段映射DTO列表
     * @param clearMappingIdOnDisabled  更新链路传 true：关闭转换时清空映射配置ID，避免悬空外键指向
     *                                  已被 clearFieldMappingData 删除的记录；保存链路传 false
     * @return 构建产物（数据映射与字段映射列表，由调用方持久化）
     */
    public TaskMappingBuildResult build(TransformTask transformTask,
                                        TaskBindingContext binding,
                                        List<TaskFieldMappingDTO> requestFieldMappingList,
                                        List<TaskFieldMappingDTO> responseFieldMappingList,
                                        boolean clearMappingIdOnDisabled) {
        List<DataMapping> dataMappingList = new ArrayList<>();
        List<FieldMapping> fieldMappingList = new ArrayList<>();
        if (Boolean.TRUE.equals(transformTask.getRequestTransform())) {
            long requestMappingId = IdUtil.getSnowflakeNextId();
            DataMapping dataMapping = new DataMapping();
            dataMapping.setId(requestMappingId);
            dataMapping.setModelCode(binding.sourceModel().getCode());
            dataMapping.setMappingName(binding.sourceModel().getName() + "-请求字段映射");
            dataMapping.setMappingType(MappingTypeEnum.REQUEST.getCode());
            dataMappingList.add(dataMapping);
            transformTask.setRequestMappingId(requestMappingId);
            ArgumentAssert.notEmpty(requestFieldMappingList, "资源入参字段映射列表不能为空");
            mutationSupport.validateUniqueFieldMappings("请求", requestFieldMappingList);
            validateFieldMappingOwnership(requestFieldMappingList, binding.sourceApi(),
                    binding.targetApi(), MappingTypeEnum.REQUEST, "请求");
            // ME-5 批次预加载：一次批量查询循环内需要的规则与源字段，消除循环 getById
            TransformTaskMutationSupport.FieldMappingConfigBatch requestConfigBatch =
                    mutationSupport.preloadFieldMappingConfig(requestFieldMappingList);
            for (TaskFieldMappingDTO taskFieldMappingDto : requestFieldMappingList) {
                FieldMapping fieldMapping = new FieldMapping();
                fieldMapping.setMappingId(requestMappingId);
                mutationSupport.fillFieldMappingConfig(fieldMapping, taskFieldMappingDto, requestConfigBatch);
                fieldMappingList.add(fieldMapping);
            }
        } else if (clearMappingIdOnDisabled) {
            // 关闭请求转换时清空映射配置ID，避免悬空外键指向已被 clearFieldMappingData 删除的记录
            transformTask.setRequestMappingId(null);
        }
        if (Boolean.TRUE.equals(transformTask.getResponseTransform())) {
            long responseMappingId = IdUtil.getSnowflakeNextId();
            DataMapping dataMapping = new DataMapping();
            dataMapping.setId(responseMappingId);
            dataMapping.setModelCode(binding.targetModel().getCode());
            dataMapping.setMappingName(binding.targetModel().getName() + "-响应字段映射");
            dataMapping.setMappingType(MappingTypeEnum.RESPONSE.getCode());
            dataMappingList.add(dataMapping);
            transformTask.setResponseMappingId(responseMappingId);
            ArgumentAssert.notEmpty(responseFieldMappingList, "资源出参字段映射列表不能为空");
            mutationSupport.validateUniqueFieldMappings("响应", responseFieldMappingList);
            validateFieldMappingOwnership(responseFieldMappingList, binding.sourceApi(),
                    binding.targetApi(), MappingTypeEnum.RESPONSE, "响应");
            // ME-5 批次预加载：一次批量查询循环内需要的规则与源字段，消除循环 getById
            TransformTaskMutationSupport.FieldMappingConfigBatch responseConfigBatch =
                    mutationSupport.preloadFieldMappingConfig(responseFieldMappingList);
            for (TaskFieldMappingDTO taskFieldMappingDto : responseFieldMappingList) {
                FieldMapping fieldMapping = new FieldMapping();
                fieldMapping.setMappingId(responseMappingId);
                mutationSupport.fillFieldMappingConfig(fieldMapping, taskFieldMappingDto, responseConfigBatch);
                fieldMappingList.add(fieldMapping);
            }
        } else if (clearMappingIdOnDisabled) {
            // 关闭响应转换时清空映射配置ID，避免悬空外键指向已被 clearFieldMappingData 删除的记录
            transformTask.setResponseMappingId(null);
        }
        return new TaskMappingBuildResult(dataMappingList, fieldMappingList);
    }

    /**
     * 校验字段映射的源/目标字段ID确实存在且归属绑定的API，防止错挂其它API的字段定义。
     *
     * <p>
     * 方向与导入链路一致：请求映射取源API与目标API的请求字段，响应映射取源API与目标API的响应字段。
     * </p>
     *
     * @param fieldMappingList 字段映射列表
     * @param sourceApi        源API
     * @param targetApi        目标API
     * @param mappingType      映射类型（请求/响应）
     * @param label            错误提示中的映射用途描述
     */
    private void validateFieldMappingOwnership(List<TaskFieldMappingDTO> fieldMappingList,
                                               Api sourceApi,
                                               Api targetApi,
                                               MappingTypeEnum mappingType,
                                               String label) {
        if (CollectionUtils.isEmpty(fieldMappingList)) {
            return;
        }
        Set<Long> sourceFieldIds = fieldMappingList.stream()
                .filter(Objects::nonNull)
                .map(TaskFieldMappingDTO::getSourceFieldId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> targetFieldIds = fieldMappingList.stream()
                .filter(Objects::nonNull)
                .map(TaskFieldMappingDTO::getTargetFieldId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, Long> sourceFieldApiMap = loadFieldApiMap(sourceFieldIds, mappingType);
        Map<Long, Long> targetFieldApiMap = loadFieldApiMap(targetFieldIds, mappingType);
        for (int index = 0; index < fieldMappingList.size(); index++) {
            TaskFieldMappingDTO fieldMapping = fieldMappingList.get(index);
            String position = "第" + (index + 1) + "条" + label;
            assertFieldOwnership(sourceFieldApiMap, fieldMapping.getSourceFieldId(),
                    sourceApi.getId(), position + "字段映射的源字段不属于源API");
            assertFieldOwnership(targetFieldApiMap, fieldMapping.getTargetFieldId(),
                    targetApi.getId(), position + "字段映射的目标字段不属于目标API");
        }
    }

    /**
     * 按字段类型批量加载字段ID与所属API的映射。
     *
     * @param fieldIds    字段ID集合
     * @param mappingType 映射类型（请求字段/响应字段）
     * @return 字段ID到所属API ID的映射
     */
    private Map<Long, Long> loadFieldApiMap(Set<Long> fieldIds, MappingTypeEnum mappingType) {
        if (fieldIds.isEmpty()) {
            return Map.of();
        }
        if (MappingTypeEnum.REQUEST.equals(mappingType)) {
            List<ApiRequestField> fieldList = apiRequestFieldRepository.list(new LambdaQueryWrapper<ApiRequestField>()
                    .in(ApiRequestField::getId, fieldIds));
            return fieldList.stream()
                    .collect(Collectors.toMap(ApiRequestField::getId, ApiRequestField::getApiId));
        }
        List<ApiResponseField> fieldList = apiResponseFieldRepository.list(new LambdaQueryWrapper<ApiResponseField>()
                .in(ApiResponseField::getId, fieldIds));
        return fieldList.stream()
                .collect(Collectors.toMap(ApiResponseField::getId, ApiResponseField::getApiId));
    }

    /**
     * 断言字段存在且归属预期的API。
     *
     * @param fieldApiMap   字段ID到所属API ID的映射
     * @param fieldId       字段ID
     * @param expectedApiId 预期归属的API ID
     * @param message       断言失败提示
     */
    private void assertFieldOwnership(Map<Long, Long> fieldApiMap, Long fieldId, Long expectedApiId, String message) {
        ArgumentAssert.isTrue(fieldId != null && expectedApiId != null
                && Objects.equals(fieldApiMap.get(fieldId), expectedApiId), message);
    }

    /**
     * 映射构建产物：待持久化的数据映射与字段映射列表。
     */
    public record TaskMappingBuildResult(List<DataMapping> dataMappingList, List<FieldMapping> fieldMappingList) {
    }
}
