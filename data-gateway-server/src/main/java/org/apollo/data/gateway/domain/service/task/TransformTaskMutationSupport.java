package org.apollo.data.gateway.domain.service.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.domain.model.dto.task.TaskFieldMappingDTO;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRequestFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ModelRepository;
import org.apollo.data.gateway.domain.repository.mapping.DataMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.MappingRuleRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.api.Model;
import org.apollo.data.gateway.infrastructure.entity.mapping.DataMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.enums.ApiRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.MappingTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingModeEnum;
import org.apollo.data.gateway.infrastructure.framework.mapping.mode.MappingModePluginRegistry;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleBindingSlot;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleConfig;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleConfigParser;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleSkeletonProvider;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleType;
import org.apollo.data.gateway.infrastructure.framework.mapping.skeleton.RuleTemplateBindingContext;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.function.Function;

/**
 * 数据转换任务共享领域原语：API/模型绑定解析、字段映射配置生成与校验、
 * 映射数据清理与缓存失效。供 {@link TransformTaskServiceImpl} 的保存/更新/删除主链、
 * {@link TransformTaskExcelImporter} 导入链路与 {@link TransformTaskExcelExporter} 共用。
 *
 * <p>本类只承载原实现中逐字搬移的方法，不引入新的行为。</p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TransformTaskMutationSupport {

    private final TransformTaskRepository transformTaskRepository;
    private final DataMappingRepository dataMappingRepository;
    private final FieldMappingRepository fieldMappingRepository;
    private final ApiRequestFieldRepository apiRequestFieldRepository;
    private final ApiRepository apiRepository;
    private final ModelRepository modelRepository;
    private final MappingRuleRepository mappingRuleRepository;
    private final MappingRuleConfigParser mappingRuleConfigParser;
    private final MappingRuleSkeletonProvider mappingRuleSkeletonProvider;
    private final MappingModePluginRegistry mappingModePluginRegistry;

    /**
     * 解析任务的源/目标API绑定对，校验API存在且用途角色正确。
     */
    public ApiBindingPair resolveTaskApis(String sourceAppId,
                                           String sourceModelCode,
                                           String targetAppId,
                                           String targetModelCode) {
        Api sourceApi = apiRepository.getApiByModelCode(sourceAppId, sourceModelCode);
        ArgumentAssert.notNull(sourceApi, "源API接口不存在");
        ArgumentAssert.isTrue(ApiRoleEnum.SOURCE.getCode().equals(sourceApi.getApiRole()), "源API接口用途角色必须为SOURCE");
        Api targetApi = apiRepository.getApiByModelCode(targetAppId, targetModelCode);
        ArgumentAssert.notNull(targetApi, "目标API接口不存在");
        ArgumentAssert.isTrue(ApiRoleEnum.TARGET.getCode().equals(targetApi.getApiRole()), "目标API接口用途角色必须为TARGET");
        return new ApiBindingPair(sourceApi, targetApi);
    }

    /**
     * 按应用类型与模型编码解析模型记录。
     */
    public Model resolveApiModel(String appType, String modelCode, String errorMessage) {
        Model model = modelRepository.getByCode(appType, modelCode);
        ArgumentAssert.notNull(model, errorMessage);
        return model;
    }

    /**
     * 填充任务字段映射中的 FieldMapping 级配置。
     */
    public void fillFieldMappingConfig(FieldMapping fieldMapping, TaskFieldMappingDTO taskFieldMappingDto) {
        fillFieldMappingConfig(fieldMapping, taskFieldMappingDto, null);
    }

    /**
     * 字段映射配置批次预加载缓存：一次保存/导入批次内按 ID 批量加载规则与源字段，
     * 消除逐条映射的循环 getById（ME-5）。缓存未命中时自动回退单条查询，行为与逐条查询一致。
     */
    public static final class FieldMappingConfigBatch {

        private final Map<Long, MappingRule> mappingRuleMap;

        private final Map<Long, ApiRequestField> sourceFieldMap;

        private FieldMappingConfigBatch(Map<Long, MappingRule> mappingRuleMap, Map<Long, ApiRequestField> sourceFieldMap) {
            this.mappingRuleMap = mappingRuleMap;
            this.sourceFieldMap = sourceFieldMap;
        }

        private MappingRule getMappingRule(Long ruleId) {
            return mappingRuleMap.get(ruleId);
        }

        private ApiRequestField getSourceField(Long sourceFieldId) {
            return sourceFieldMap.get(sourceFieldId);
        }
    }

    /**
     * 按批次预收集字段映射涉及的规则 ID 与源字段 ID，批量查询后构造缓存。
     */
    public FieldMappingConfigBatch preloadFieldMappingConfig(List<TaskFieldMappingDTO> taskFieldMappingList) {
        if (CollectionUtils.isEmpty(taskFieldMappingList)) {
            return new FieldMappingConfigBatch(Map.of(), Map.of());
        }
        Set<Long> ruleIds = new LinkedHashSet<>();
        Set<Long> sourceFieldIds = new LinkedHashSet<>();
        for (TaskFieldMappingDTO taskFieldMappingDto : taskFieldMappingList) {
            if (taskFieldMappingDto == null) {
                continue;
            }
            MappingRuleBindingSlot.list().forEach(slot -> addIfNotNull(ruleIds, slot.ruleId(taskFieldMappingDto)));
            addIfNotNull(sourceFieldIds, taskFieldMappingDto.getSourceFieldId());
        }
        Map<Long, MappingRule> mappingRuleMap = ruleIds.isEmpty() ? Map.of()
                : mappingRuleRepository.listByIds(ruleIds).stream()
                .collect(Collectors.toMap(MappingRule::getId, Function.identity(), (first, second) -> first));
        Map<Long, ApiRequestField> sourceFieldMap = sourceFieldIds.isEmpty() ? Map.of()
                : apiRequestFieldRepository.listByIds(sourceFieldIds).stream()
                .collect(Collectors.toMap(ApiRequestField::getId, Function.identity(), (first, second) -> first));
        return new FieldMappingConfigBatch(mappingRuleMap, sourceFieldMap);
    }

    private static void addIfNotNull(Set<Long> ids, Long id) {
        if (id != null) {
            ids.add(id);
        }
    }

    /**
     * 使用批次预加载缓存填充任务字段映射中的 FieldMapping 级配置。
     */
    public void fillFieldMappingConfig(FieldMapping fieldMapping,
                                       TaskFieldMappingDTO taskFieldMappingDto,
                                       FieldMappingConfigBatch configBatch) {
        ArgumentAssert.notNull(taskFieldMappingDto.getSourceFieldId(), "源字段不能为空");
        ArgumentAssert.notNull(taskFieldMappingDto.getTargetFieldId(), "目标字段不能为空");
        ArgumentAssert.notEmpty(taskFieldMappingDto.getMappingMode(), "取值模式不能为空");
        MappingModeEnum mappingMode = MappingModeEnum.get(taskFieldMappingDto.getMappingMode());
        ArgumentAssert.notNull(mappingMode, "取值模式不合法");
        mappingModePluginRegistry.sanitize(taskFieldMappingDto, fieldMapping, mappingMode);
        fieldMapping.setTransformExpr(buildMappingRuleSnapshot(
                taskFieldMappingDto,
                mappingMode,
                MappingRuleBindingSlot.list().stream()
                        .map(slot -> slot.bind(fieldMapping))
                        .toList(),
                configBatch));
    }

    private String buildMappingRuleSnapshot(TaskFieldMappingDTO taskFieldMappingDto,
                                            MappingModeEnum mappingMode,
                                            List<MappingRuleBindingSlot.RuleBinding> ruleBindings,
                                            FieldMappingConfigBatch configBatch) {
        MappingRuleConfig ruleConfig = mappingRuleConfigParser.parse(taskFieldMappingDto.getTransformExpr());
        for (MappingRuleBindingSlot.RuleBinding ruleBinding : ruleBindings) {
            if (!ruleBinding.hasRule()) {
                mappingRuleSkeletonProvider.mergeRuleConfig(ruleBinding.ruleType(), ruleConfig, new MappingRuleConfig());
            }
        }
        boolean ruleSnapshotApplied = false;
        for (MappingRuleBindingSlot.RuleBinding ruleBinding : ruleBindings) {
            if (ruleBinding.hasRule()) {
                MappingRule mappingRule = getMappingRule(ruleBinding.ruleId(), configBatch);
                mergeTemplateRule(ruleBinding.ruleType(), ruleConfig, mappingRule, taskFieldMappingDto.getSourceFieldId(), configBatch);
                validateRuleTemplateParams(mappingRule, ruleConfig);
                ruleSnapshotApplied = true;
            }
        }
        if (!ruleSnapshotApplied && !hasSanitizedRuleConfig(mappingMode, taskFieldMappingDto)) {
            return taskFieldMappingDto.getTransformExpr();
        }
        return writeRuleConfig(ruleConfig);
    }

    private boolean hasSanitizedRuleConfig(MappingModeEnum mappingMode, TaskFieldMappingDTO taskFieldMappingDto) {
        boolean unsupportedRuleConfigProvided = MappingRuleBindingSlot.list().stream()
                .anyMatch(slot -> slot.ruleId(taskFieldMappingDto) != null
                        && !mappingMode.getCapability().supportedRuleTypes().contains(slot.ruleType()));
        return unsupportedRuleConfigProvided
                || MappingRuleBindingSlot.TYPE_CONVERSION.ruleId(taskFieldMappingDto) == null
                && hasText(taskFieldMappingDto.getTransformExpr());
    }

    private MappingRule getMappingRule(Long ruleId, FieldMappingConfigBatch configBatch) {
        if (configBatch != null) {
            MappingRule cachedMappingRule = configBatch.getMappingRule(ruleId);
            if (cachedMappingRule != null) {
                return cachedMappingRule;
            }
        }
        MappingRule mappingRule = mappingRuleRepository.getById(ruleId);
        ArgumentAssert.notNull(mappingRule, "映射通用规则不存在");
        return mappingRule;
    }

    private void mergeTemplateRule(MappingRuleType ruleType,
                                   MappingRuleConfig bindingRuleConfig,
                                   MappingRule templateRule,
                                   Long sourceFieldId,
                                   FieldMappingConfigBatch configBatch) {
        MappingRuleConfig templateRuleConfig = mappingRuleConfigParser.parseRule(templateRule, ruleType);
        mappingRuleSkeletonProvider.mergeTemplateRule(
                ruleType,
                bindingRuleConfig,
                templateRuleConfig,
                new RuleTemplateBindingContext(readRuleNode(templateRule), sourceFieldPath(sourceFieldId, configBatch)));
    }

    private void validateRuleTemplateParams(MappingRule mappingRule, MappingRuleConfig ruleConfig) {
        for (String name : mappingRuleSkeletonProvider.requiredTemplateParamNames(mappingRule.getTemplateParams())) {
            if (!mappingRuleSkeletonProvider.isTemplateParamResolved(name, ruleConfig)) {
                throw new IllegalArgumentException("映射规则模板参数未配置：" + name);
            }
        }
    }

    private JsonNode readRuleNode(MappingRule mappingRule) {
        try {
            return DataMappingRequestResolver.OBJECT_MAPPER.readTree(mappingRule.getRuleConfig());
        } catch (Exception ex) {
            throw new IllegalArgumentException("非法映射规则配置", ex);
        }
    }

    private String sourceFieldPath(Long sourceFieldId, FieldMappingConfigBatch configBatch) {
        if (sourceFieldId == null) {
            return null;
        }
        if (configBatch != null) {
            ApiRequestField cachedSourceField = configBatch.getSourceField(sourceFieldId);
            if (cachedSourceField != null) {
                return cachedSourceField.getFieldPath();
            }
        }
        ApiRequestField sourceField = apiRequestFieldRepository.getById(sourceFieldId);
        return sourceField == null ? null : sourceField.getFieldPath();
    }

    /**
     * 非空文本判断。
     */
    public boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    /**
     * 校验字段映射列表中业务键不重复。
     */
    public void validateUniqueFieldMappings(String label, List<TaskFieldMappingDTO> fieldMappingList) {
        Set<String> uniqueKeys = new HashSet<>();
        for (int index = 0; index < fieldMappingList.size(); index++) {
            TaskFieldMappingDTO fieldMapping = fieldMappingList.get(index);
            // null元素会让后续解引用直接NPE（500），这里显式转为参数错误（400）
            ArgumentAssert.notNull(fieldMapping, "第" + (index + 1) + "条" + label + "字段映射不能为空");
            String uniqueKey = fieldMappingUniqueKey(fieldMapping);
            if (!uniqueKeys.add(uniqueKey)) {
                throw new IllegalArgumentException("第" + (index + 1) + "条" + label + "字段映射重复");
            }
        }
    }

    private String fieldMappingUniqueKey(TaskFieldMappingDTO fieldMapping) {
        String mappingMode = fieldMapping.getMappingMode();
        return joinUniqueParts(
                fieldMapping.getTargetFieldId(),
                mappingMode,
                effectiveModeUniqueValue(fieldMapping, mappingMode));
    }

    private String effectiveModeUniqueValue(TaskFieldMappingDTO fieldMapping, String mappingMode) {
        MappingModeEnum mode = MappingModeEnum.get(mappingMode);
        if (mode == null) {
            return "";
        }
        return switch (mode) {
            case SOURCE_VALUE -> joinUniqueParts(
                    fieldMapping.getSourceFieldId(),
                    fieldMapping.getDefaultRuleId(),
                    fieldMapping.getTypeConversionRuleId(),
                    normalizeText(fieldMapping.getTransformExpr()));
            case STATIC_VALUE -> joinUniqueParts(
                    normalizeText(fieldMapping.getStaticValue()),
                    fieldMapping.getTypeConversionRuleId(),
                    normalizeText(fieldMapping.getTransformExpr()));
            case VALUE_MAPPING -> joinUniqueParts(
                    fieldMapping.getSourceFieldId(),
                    fieldMapping.getValueMappingId());
            case ADVANCED -> joinUniqueParts(
                    fieldMapping.getSourceFieldId(),
                    fieldMapping.getDefaultRuleId(),
                    fieldMapping.getConditionRuleId(),
                    fieldMapping.getComposeRuleId(),
                    fieldMapping.getTypeConversionRuleId(),
                    normalizeText(fieldMapping.getTransformExpr()));
        };
    }

    private String joinUniqueParts(Object... values) {
        return Stream.of(values)
                .map(this::encodeUniquePart)
                .collect(Collectors.joining());
    }

    private String encodeUniquePart(Object value) {
        String text = valueOf(value);
        return text.length() + ":" + text;
    }

    private String valueOf(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private String normalizeText(String value) {
        return value == null ? "" : value.trim();
    }

    private String writeRuleConfig(MappingRuleConfig ruleConfig) {
        if (isEmptyRuleConfig(ruleConfig)) {
            return null;
        }
        try {
            return DataMappingRequestResolver.OBJECT_MAPPER.copy()
                    .setDefaultPropertyInclusion(JsonInclude.Include.NON_NULL)
                    .writeValueAsString(ruleConfig);
        } catch (Exception ex) {
            throw new IllegalArgumentException("生成映射规则快照失败", ex);
        }
    }

    private boolean isEmptyRuleConfig(MappingRuleConfig ruleConfig) {
        return ruleConfig == null
                || mappingRuleSkeletonProvider.ruleTypes().stream()
                .noneMatch(ruleType -> mappingRuleSkeletonProvider.hasRuleConfig(ruleType, ruleConfig));
    }

    /**
     * 校验目标入参规则是合法的JSON对象。
     */
    public void validateTargetParamRuleSchema(String targetParamRuleSchema, String taskLabel) {
        try {
            JsonNode jsonNode = DataMappingRequestResolver.OBJECT_MAPPER.readTree(targetParamRuleSchema);
            ArgumentAssert.notNull(jsonNode, taskLabel + "目标入参规则必须是JSON对象");
            ArgumentAssert.isTrue(jsonNode.isObject(), taskLabel + "目标入参规则必须是JSON对象");
        } catch (Exception ex) {
            throw new IllegalArgumentException(taskLabel + "目标入参规则JSON非法", ex);
        }
    }

    /**
     * 删除任务的数据映射配置。
     *
     * @param transformTask 数据转换任务表
     */
    public void clearFieldMappingData(TransformTask transformTask) {
        Long originalRequestMappingId = transformTask.getRequestMappingId();
        if (ObjectUtils.isNotEmpty(originalRequestMappingId)) {
            dataMappingRepository.removeById(originalRequestMappingId);
            fieldMappingRepository.remove(new LambdaQueryWrapper<FieldMapping>()
                    .eq(FieldMapping::getMappingId, originalRequestMappingId));
        }
        Long originalResponseMappingId = transformTask.getResponseMappingId();
        if (ObjectUtils.isNotEmpty(originalResponseMappingId)) {
            dataMappingRepository.removeById(originalResponseMappingId);
            fieldMappingRepository.remove(new LambdaQueryWrapper<FieldMapping>()
                    .eq(FieldMapping::getMappingId, originalResponseMappingId));
        }
    }

    /**
     * 重置导入字段映射的标识与审计字段。
     */
    public void resetImportedFieldMapping(FieldMapping fieldMapping, Long mappingId, String tenantId) {
        fieldMapping.setId(null);
        fieldMapping.setMappingId(mappingId);
        fieldMapping.setTenantId(tenantId);
        String importUser = currentImportUser();
        fieldMapping.setCreatedBy(importUser);
        fieldMapping.setCreatedAt(null);
        fieldMapping.setUpdatedBy(importUser);
        fieldMapping.setUpdatedAt(null);
    }

    /**
     * 解析当前导入操作人。
     */
    public String currentImportUser() {
        String account = RequestLocalContextHolder.getAccount();
        if (hasText(account)) {
            return account;
        }
        String name = RequestLocalContextHolder.getName();
        return hasText(name) ? name : "system";
    }

    /**
     * 静默清理任务列表缓存，失败仅记录日志。
     */
    public void clearTransformTaskCacheQuietly(String appId, String modelCode) {
        try {
            transformTaskRepository.clearTransformTaskListCache(appId, modelCode);
        } catch (Exception ex) {
            log.error("导入提交后清理任务缓存失败：appId={}, modelCode={}", appId, modelCode, ex);
        }
    }

    /**
     * 静默清理字段映射缓存，失败仅记录日志。
     */
    public void clearFieldMappingCacheQuietly(Long mappingId) {
        try {
            fieldMappingRepository.clearFieldMappingCache(mappingId);
        } catch (Exception ex) {
            log.error("导入提交后清理字段映射缓存失败：mappingId={}", mappingId, ex);
        }
    }
}

/**
 * 任务的源/目标API绑定对。
 */
record ApiBindingPair(Api sourceApi, Api targetApi) {
}

/**
 * 任务列表缓存业务键。
 */
record TransformTaskCacheKey(String appId, String modelCode) {
}
