package org.apollo.data.gateway.domain.service.task;

import cn.hutool.core.io.IoUtil;
import cn.hutool.core.util.IdUtil;
import com.alibaba.fastjson.JSONArray;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.compress.utils.FileNameUtils;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.domain.model.dto.task.TaskFieldMappingDTO;
import org.apollo.data.gateway.domain.model.vo.task.*;
import org.apollo.data.gateway.domain.repository.api.ApiRequestFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ApiResponseFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ModelRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.mapping.DataMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.domain.service.mapping.SchemaRuleBindingService;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
import org.apollo.data.gateway.infrastructure.entity.api.Model;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.entity.mapping.DataMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.enums.ApiRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.ImportModeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.MappingTypeEnum;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 数据转换任务 JSON 配置导入器：解析导入文件、校验、落库并登记事务提交后的缓存失效。
 *
 * <p>应用/模型/API 基础数据在循环前批量装载，循环内仅做内存查找；
 * 分布式锁与事务边界由 {@link TransformTaskServiceImpl} 的公开入口持有，
 * 本类方法均在既有事务内执行，不引入新的行为。</p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TransformTaskExcelImporter {

    private static final String IMPORT_MODE_FULL_COVER = "FULL_COVER";

    private static final String IMPORT_MODE_UPDATE_COVER = "UPDATE_COVER";

    private static final long MAX_IMPORT_FILE_SIZE = 10L * 1024L * 1024L;

    private static final int MAX_IMPORT_TASK_COUNT = 1_000;

    private static final int MAX_IMPORT_FIELD_MAPPING_COUNT = 5_000;

    private final TransformTaskRepository transformTaskRepository;
    private final DataMappingRepository dataMappingRepository;
    private final FieldMappingRepository fieldMappingRepository;
    private final ApiRequestFieldRepository apiRequestFieldRepository;
    private final ApiResponseFieldRepository apiResponseFieldRepository;
    private final ApplicationRepository applicationRepository;
    private final ModelRepository modelRepository;
    private final ApiRepository apiRepository;
    private final TransformTaskMutationSupport mutationSupport;
    private final SchemaRuleBindingService schemaRuleBindingService;

    /**
     * JSON任务配置导入；导入方式为空时默认覆盖导入。
     *
     * @param multipartFile JSON配置文件
     * @param importMode    FULL_COVER / UPDATE_COVER，为空时默认 UPDATE_COVER
     * @return Boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public Boolean importExcel(MultipartFile multipartFile, String importMode) throws IOException {
        String tenantId = RequestLocalContextHolder.getTenantId();
        ArgumentAssert.notEmpty(tenantId, "租户上下文不能为空");
        ImportModeEnum importModeEnum = ObjectUtils.isEmpty(importMode) ? ImportModeEnum.UPDATE_COVER : ImportModeEnum.get(importMode);
        ArgumentAssert.notNull(importModeEnum, "导入方式不正确");
        return switch (importModeEnum) {
            case UPDATE_COVER -> doImportExcelCoverTask(multipartFile);
            case FULL_COVER -> doImportExcelFullCover(multipartFile);
        };
    }

    private Boolean doImportExcelFullCover(MultipartFile multipartFile) throws IOException {
        ImportedTransformTaskData importedData = buildImportedTransformTaskData(multipartFile);
        List<TransformTask> originalTransformTaskList = transformTaskRepository.list();
        List<Long> originalFieldMappingIds = originalTransformTaskList.stream()
                .flatMap(task -> Stream.of(task.getRequestMappingId(), task.getResponseMappingId()))
                .filter(Objects::nonNull)
                .toList();
        transformTaskRepository.deleteByTenantId(importedData.tenantId());
        dataMappingRepository.deleteByTenantId(importedData.tenantId());
        fieldMappingRepository.deleteByTenantId(importedData.tenantId());
        saveImportedTransformTaskData(importedData);
        registerImportedCacheInvalidation(
                originalTransformTaskList,
                importedData.transformTaskList(),
                originalFieldMappingIds,
                importedData.fieldMappingList());
        return Boolean.TRUE;
    }

    private Boolean doImportExcelCoverTask(MultipartFile multipartFile) throws IOException {
        ImportedTransformTaskData importedData = buildImportedTransformTaskData(multipartFile);
        List<TransformTask> originalTransformTaskList = clearImportedTaskMatches(importedData.transformTaskList());
        List<Long> originalFieldMappingIds = originalTransformTaskList.stream()
                .flatMap(task -> Stream.of(task.getRequestMappingId(), task.getResponseMappingId()))
                .filter(Objects::nonNull)
                .toList();
        saveImportedTransformTaskData(importedData);
        registerImportedCacheInvalidation(
                originalTransformTaskList,
                importedData.transformTaskList(),
                originalFieldMappingIds,
                importedData.fieldMappingList());
        return Boolean.TRUE;
    }

    /**
     * 解析导入文件并构建任务上下文：基础数据批量装载，映射配置按任务逐一装配。
     */
    private ImportedTransformTaskData buildImportedTransformTaskData(MultipartFile multipartFile) throws IOException {
        validateImportFile(multipartFile);
        List<TransformTaskExportVO> taskExportVoList = parseImportFile(multipartFile);
        validateUniqueImportedTasks(taskExportVoList);
        String tenantId = RequestLocalContextHolder.getTenantId();
        ArgumentAssert.notEmpty(tenantId, "租户上下文不能为空");
        Map<String, Application> applicationMap = loadImportedApplications(taskExportVoList);
        Map<String, Model> modelMap = loadImportedModelMap(taskExportVoList);
        Map<String, Api> apiMap = loadImportedApiMap(taskExportVoList, applicationMap);
        Set<ApiFieldKey> requestFieldKeys = new HashSet<>();
        Set<ApiFieldKey> responseFieldKeys = new HashSet<>();
        List<ImportedTaskContext> taskContextList = buildImportedTaskContexts(
                taskExportVoList, applicationMap, modelMap, apiMap, tenantId, requestFieldKeys, responseFieldKeys);
        Map<ApiFieldKey, Long> requestFieldIdMap = loadApiRequestFieldIds(requestFieldKeys);
        Map<ApiFieldKey, Long> responseFieldIdMap = loadApiResponseFieldIds(responseFieldKeys);
        List<TransformTask> finalTransformTaskList = Lists.newArrayList();
        List<DataMapping> finalDataMappingList = Lists.newArrayList();
        List<FieldMapping> finalFieldMappingList = Lists.newArrayList();
        for (ImportedTaskContext taskContext : taskContextList) {
            assembleImportedTaskMappings(taskContext, tenantId, requestFieldIdMap, responseFieldIdMap,
                    finalTransformTaskList, finalDataMappingList, finalFieldMappingList);
        }
        return new ImportedTransformTaskData(tenantId, finalTransformTaskList, finalDataMappingList, finalFieldMappingList);
    }

    private List<TransformTaskExportVO> parseImportFile(MultipartFile multipartFile) throws IOException {
        String apiJson = IoUtil.read(multipartFile.getInputStream(), StandardCharsets.UTF_8);
        List<TransformTaskExportVO> transformTaskExportVoList = JSONArray.parseArray(apiJson, TransformTaskExportVO.class);
        ArgumentAssert.notEmpty(transformTaskExportVoList, "导入数据不能为空");
        ArgumentAssert.isTrue(transformTaskExportVoList.size() <= MAX_IMPORT_TASK_COUNT,
                "导入任务数量不能超过" + MAX_IMPORT_TASK_COUNT + "条");
        return transformTaskExportVoList;
    }

    private void validateImportFile(MultipartFile multipartFile) {
        ArgumentAssert.notNull(multipartFile, "导入文件不能为空");
        ArgumentAssert.isTrue(!multipartFile.isEmpty(), "导入文件不能为空");
        ArgumentAssert.isTrue(multipartFile.getSize() <= MAX_IMPORT_FILE_SIZE, "导入文件大小不能超过10MB");
        String originalFilename = multipartFile.getOriginalFilename();
        String extension = FileNameUtils.getExtension(originalFilename).toLowerCase();
        ArgumentAssert.isTrue("json".equals(extension), "不是json文件,校验失败");
    }

    private String importTaskLabel(int index, TransformTaskExportVO taskExportVo) {
        return "第" + (index + 1) + "条任务[" + Objects.requireNonNullElse(taskExportVo.getTaskName(), "") + "]";
    }

    private void validateUniqueImportedTasks(List<TransformTaskExportVO> taskExportVoList) {
        Set<String> taskKeys = new HashSet<>();
        for (int index = 0; index < taskExportVoList.size(); index++) {
            TransformTaskExportVO taskExportVo = taskExportVoList.get(index);
            String taskKey = Stream.of(
                    taskExportVo.getSourceAppType(),
                    taskExportVo.getSourceModelCode(),
                    taskExportVo.getTargetAppType(),
                    taskExportVo.getTargetModelCode()
            ).map(value -> value == null ? "" : value).collect(Collectors.joining("|"));
            if (!taskKeys.add(taskKey)) {
                throw new IllegalArgumentException(importTaskLabel(index, taskExportVo) + "任务业务键重复");
            }
        }
    }

    private void validateImportedTaskHeader(TransformTaskExportVO taskExportVo, String taskLabel) {
        ArgumentAssert.notEmpty(taskExportVo.getTaskName(), taskLabel + "任务名称不能为空");
        ArgumentAssert.notEmpty(taskExportVo.getSourceAppType(), taskLabel + "源应用不能为空");
        ArgumentAssert.notEmpty(taskExportVo.getSourceModelCode(), taskLabel + "源数据模型不能为空");
        ArgumentAssert.notEmpty(taskExportVo.getTargetAppType(), taskLabel + "目标应用不能为空");
        ArgumentAssert.notEmpty(taskExportVo.getTargetModelCode(), taskLabel + "目标数据模型不能为空");
        ArgumentAssert.notNull(taskExportVo.getRequestTransform(), taskLabel + "请求数据转换不能为空");
        ArgumentAssert.notNull(taskExportVo.getRequestShouldReEncrypt(), taskLabel + "目标请求加密配置不能为空");
        ArgumentAssert.notNull(taskExportVo.getResponseShouldReEncrypt(), taskLabel + "响应数据加密配置不能为空");
        ArgumentAssert.notNull(taskExportVo.getResponseTransform(), taskLabel + "响应数据转换不能为空");
    }

    /**
     * 批量装载导入文件涉及的应用，按 appType 建立索引。
     */
    private Map<String, Application> loadImportedApplications(List<TransformTaskExportVO> taskExportVoList) {
        List<String> appTypeList = Stream.concat(
                        taskExportVoList.stream().map(TransformTaskExportVO::getSourceAppType),
                        taskExportVoList.stream().map(TransformTaskExportVO::getTargetAppType))
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        return applicationRepository.listByAppTypeList(appTypeList).stream().collect(Collectors.toMap(
                Application::getAppType, Function.identity(), (k1, k2) -> {
                    throw new IllegalArgumentException("应用类型存在重复配置：" + k1.getAppType());
                }));
    }

    /**
     * 批量装载导入文件涉及的模型，按 type|modelCode 建立索引。
     */
    private Map<String, Model> loadImportedModelMap(List<TransformTaskExportVO> taskExportVoList) {
        Set<String> modelCodes = collectImportedModelCodes(taskExportVoList);
        return modelRepository.listByCodes(modelCodes).stream()
                .collect(Collectors.toMap(model -> model.getType() + "|" + model.getCode(),
                        Function.identity(), (k1, k2) -> k1));
    }

    private Set<String> collectImportedModelCodes(List<TransformTaskExportVO> taskExportVoList) {
        return taskExportVoList.stream()
                .flatMap(taskExportVo -> Stream.of(taskExportVo.getSourceModelCode(), taskExportVo.getTargetModelCode()))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    /**
     * 批量装载导入文件涉及的API，按 appId|modelCode 建立索引。
     * 应用记录缺失的任务在后续任务上下文构建中按原语义报错。
     */
    private Map<String, Api> loadImportedApiMap(List<TransformTaskExportVO> taskExportVoList,
                                                Map<String, Application> applicationMap) {
        Set<String> appIdSet = new HashSet<>();
        Set<String> modelCodeSet = new HashSet<>();
        for (TransformTaskExportVO taskExportVo : taskExportVoList) {
            Application sourceApplication = applicationMap.get(taskExportVo.getSourceAppType());
            Application targetApplication = applicationMap.get(taskExportVo.getTargetAppType());
            if (ObjectUtils.isNotEmpty(sourceApplication)) {
                appIdSet.add(sourceApplication.getAppId());
                modelCodeSet.add(taskExportVo.getSourceModelCode());
            }
            if (ObjectUtils.isNotEmpty(targetApplication)) {
                appIdSet.add(targetApplication.getAppId());
                modelCodeSet.add(taskExportVo.getTargetModelCode());
            }
        }
        return apiRepository.listByAppIdAndModelCodeIn(appIdSet, modelCodeSet).stream()
                .collect(Collectors.toMap(api -> api.getAppId() + "|" + api.getModelCode(),
                        Function.identity(), (k1, k2) -> k1));
    }

    private Model requireImportedModel(Map<String, Model> modelMap, String appType, String modelCode, String errorMessage) {
        Model model = modelMap.get(appType + "|" + modelCode);
        ArgumentAssert.notNull(model, errorMessage);
        return model;
    }

    private ApiBindingPair requireImportedApiBindingPair(Map<String, Api> apiMap,
                                                         String sourceAppId, String sourceModelCode,
                                                         String targetAppId, String targetModelCode) {
        Api sourceApi = requireImportedApi(apiMap, sourceAppId, sourceModelCode, "源API接口不存在");
        ArgumentAssert.isTrue(ApiRoleEnum.SOURCE.getCode().equals(sourceApi.getApiRole()), "源数据资源用途角色必须为SOURCE");
        Api targetApi = requireImportedApi(apiMap, targetAppId, targetModelCode, "目标API接口不存在");
        ArgumentAssert.isTrue(ApiRoleEnum.TARGET.getCode().equals(targetApi.getApiRole()), "目标数据资源用途角色必须为TARGET");
        return new ApiBindingPair(sourceApi, targetApi);
    }

    private Api requireImportedApi(Map<String, Api> apiMap, String appId, String modelCode, String errorMessage) {
        Api api = apiMap.get(appId + "|" + modelCode);
        ArgumentAssert.notNull(api, errorMessage);
        return api;
    }

    /**
     * 第一轮遍历：构建任务骨架并完成基础校验，同时收集请求/响应字段定位键。
     */
    private List<ImportedTaskContext> buildImportedTaskContexts(List<TransformTaskExportVO> taskExportVoList,
                                                                Map<String, Application> applicationMap,
                                                                Map<String, Model> modelMap,
                                                                Map<String, Api> apiMap,
                                                                String tenantId,
                                                                Set<ApiFieldKey> requestFieldKeys,
                                                                Set<ApiFieldKey> responseFieldKeys) {
        List<ImportedTaskContext> taskContextList = new ArrayList<>();
        for (int index = 0; index < taskExportVoList.size(); index++) {
            TransformTaskExportVO taskExportVo = taskExportVoList.get(index);
            String taskLabel = importTaskLabel(index, taskExportVo);
            TransformTask transformTask = new TransformTask();
            transformTask.setId(IdUtil.getSnowflakeNextId());
            validateImportedTaskHeader(taskExportVo, taskLabel);
            String sourceAppType = taskExportVo.getSourceAppType();
            Application sourceApplication = applicationMap.get(sourceAppType);
            ArgumentAssert.notNull(sourceApplication, taskLabel + "源应用不存在");
            transformTask.setTenantId(tenantId);
            transformTask.setTaskId(IdUtil.objectId());
            transformTask.setTaskName(taskExportVo.getTaskName());
            transformTask.setSourceAppId(sourceApplication.getAppId());
            transformTask.setSourceAppType(sourceApplication.getAppType());
            transformTask.setSourceAppName(sourceApplication.getAppName());
            Model sourceModel = requireImportedModel(modelMap, sourceAppType, taskExportVo.getSourceModelCode(), taskLabel + "源数据模型不存在");
            transformTask.setSourceModelCode(sourceModel.getCode());
            transformTask.setSourceModelName(sourceModel.getName());
            String targetAppType = taskExportVo.getTargetAppType();
            Application targetApplication = applicationMap.get(targetAppType);
            ArgumentAssert.notNull(targetApplication, taskLabel + "目标应用不存在");
            transformTask.setTargetAppId(targetApplication.getAppId());
            transformTask.setTargetAppType(targetApplication.getAppType());
            transformTask.setTargetAppName(targetApplication.getAppName());
            Model targetModel = requireImportedModel(modelMap, targetAppType, taskExportVo.getTargetModelCode(), taskLabel + "目标数据模型不存在");
            transformTask.setTargetModelCode(targetModel.getCode());
            transformTask.setTargetModelName(targetModel.getName());
            ApiBindingPair apiBindingPair = requireImportedApiBindingPair(
                    apiMap,
                    sourceApplication.getAppId(),
                    taskExportVo.getSourceModelCode(),
                    targetApplication.getAppId(),
                    taskExportVo.getTargetModelCode());
            transformTask.setSourceApiId(apiBindingPair.sourceApi().getId());
            transformTask.setTargetApiId(apiBindingPair.targetApi().getId());
            transformTask.setTargetParamRuleSchema(taskExportVo.getTargetParamRuleSchema());
            schemaRuleBindingService.importTask(transformTask, taskLabel);
            transformTask.setRequestTransform(taskExportVo.getRequestTransform());
            transformTask.setRequestShouldReEncrypt(taskExportVo.getRequestShouldReEncrypt());
            transformTask.setResponseShouldReEncrypt(taskExportVo.getResponseShouldReEncrypt());
            transformTask.setResponseTransform(taskExportVo.getResponseTransform());
            if (Boolean.TRUE.equals(transformTask.getRequestTransform())
                    && CollectionUtils.isNotEmpty(taskExportVo.getRequestFieldMappingList())) {
                taskExportVo.getRequestFieldMappingList().stream()
                        .filter(Objects::nonNull)
                        .forEach(fieldMappingExportVo -> {
                            addApiFieldKey(requestFieldKeys, apiBindingPair.sourceApi(), fieldMappingExportVo.getSourceFieldPath());
                            addApiFieldKey(requestFieldKeys, apiBindingPair.targetApi(), fieldMappingExportVo.getTargetFieldPath());
                        });
            }
            if (Boolean.TRUE.equals(transformTask.getResponseTransform())
                    && CollectionUtils.isNotEmpty(taskExportVo.getResponseFieldMappingList())) {
                taskExportVo.getResponseFieldMappingList().stream()
                        .filter(Objects::nonNull)
                        .forEach(fieldMappingExportVo -> {
                            addApiFieldKey(responseFieldKeys, apiBindingPair.sourceApi(), fieldMappingExportVo.getSourceFieldPath());
                            addApiFieldKey(responseFieldKeys, apiBindingPair.targetApi(), fieldMappingExportVo.getTargetFieldPath());
                        });
            }
            taskContextList.add(new ImportedTaskContext(
                    taskExportVo, taskLabel, transformTask, sourceModel, targetModel, apiBindingPair));
        }
        return taskContextList;
    }

    /**
     * 第二轮遍历：按任务上下文装配数据映射与字段映射，并完成任务骨架。
     */
    private void assembleImportedTaskMappings(ImportedTaskContext taskContext,
                                              String tenantId,
                                              Map<ApiFieldKey, Long> requestFieldIdMap,
                                              Map<ApiFieldKey, Long> responseFieldIdMap,
                                              List<TransformTask> finalTransformTaskList,
                                              List<DataMapping> finalDataMappingList,
                                              List<FieldMapping> finalFieldMappingList) {
        TransformTaskExportVO taskExportVo = taskContext.exportVo();
        String taskLabel = taskContext.taskLabel();
        TransformTask transformTask = taskContext.transformTask();
        Model sourceModel = taskContext.sourceModel();
        Model targetModel = taskContext.targetModel();
        ApiBindingPair apiBindingPair = taskContext.apiBindingPair();
        if (Boolean.TRUE.equals(transformTask.getRequestTransform())) {
            TaskDataMappingExportVO requestMappingExport = taskExportVo.getRequestDataMapping();
            ArgumentAssert.notNull(requestMappingExport, taskLabel + "请求数据映射不能为空");
            DataMapping requestDataMapping = toImportedDataMapping(
                    requestMappingExport, IdUtil.getSnowflakeNextId(), tenantId,
                    MappingTypeEnum.REQUEST, sourceModel, taskLabel);
            long requestDataMappingId = requestDataMapping.getId();
            List<TaskFieldMappingExportVO> requestFieldMappingList = taskExportVo.getRequestFieldMappingList();
            ArgumentAssert.notEmpty(requestFieldMappingList, taskLabel + "资源入参字段映射列表不能为空");
            ArgumentAssert.isTrue(requestFieldMappingList.size() <= MAX_IMPORT_FIELD_MAPPING_COUNT,
                    taskLabel + "请求字段映射数量不能超过" + MAX_IMPORT_FIELD_MAPPING_COUNT + "条");
            List<TaskFieldMappingDTO> requestFieldMappingDtoList = Lists.newArrayList();
            for (TaskFieldMappingExportVO fieldMappingExportVo : requestFieldMappingList) {
                TaskFieldMappingDTO fieldMappingDto = toImportedFieldMappingDto(
                        fieldMappingExportVo, apiBindingPair.sourceApi(), apiBindingPair.targetApi(),
                        MappingTypeEnum.REQUEST, requestFieldIdMap, taskLabel);
                requestFieldMappingDtoList.add(fieldMappingDto);
            }
            // ME-5 批次预加载：DTO 全量构造后一次批量查询规则与源字段，消除循环 getById
            TransformTaskMutationSupport.FieldMappingConfigBatch requestConfigBatch =
                    mutationSupport.preloadFieldMappingConfig(requestFieldMappingDtoList);
            for (TaskFieldMappingDTO fieldMappingDto : requestFieldMappingDtoList) {
                FieldMapping fieldMapping = new FieldMapping();
                mutationSupport.resetImportedFieldMapping(fieldMapping, requestDataMappingId, tenantId);
                mutationSupport.fillFieldMappingConfig(fieldMapping, fieldMappingDto, requestConfigBatch);
                finalFieldMappingList.add(fieldMapping);
            }
            mutationSupport.validateUniqueFieldMappings(taskLabel + "请求", requestFieldMappingDtoList);
            transformTask.setRequestMappingId(requestDataMappingId);
            finalDataMappingList.add(requestDataMapping);
        }

        if (Boolean.TRUE.equals(transformTask.getResponseTransform())) {
            TaskDataMappingExportVO responseMappingExport = taskExportVo.getResponseDataMapping();
            ArgumentAssert.notNull(responseMappingExport, taskLabel + "响应数据映射不能为空");
            DataMapping responseDataMapping = toImportedDataMapping(
                    responseMappingExport, IdUtil.getSnowflakeNextId(), tenantId,
                    MappingTypeEnum.RESPONSE, targetModel, taskLabel);
            long responseDataMappingId = responseDataMapping.getId();
            List<TaskFieldMappingExportVO> responseFieldMappingList = taskExportVo.getResponseFieldMappingList();
            ArgumentAssert.notEmpty(responseFieldMappingList, taskLabel + "资源出参字段映射列表不能为空");
            ArgumentAssert.isTrue(responseFieldMappingList.size() <= MAX_IMPORT_FIELD_MAPPING_COUNT,
                    taskLabel + "响应字段映射数量不能超过" + MAX_IMPORT_FIELD_MAPPING_COUNT + "条");
            List<TaskFieldMappingDTO> responseFieldMappingDtoList = Lists.newArrayList();
            for (TaskFieldMappingExportVO fieldMappingExportVo : responseFieldMappingList) {
                TaskFieldMappingDTO fieldMappingDto = toImportedFieldMappingDto(
                        fieldMappingExportVo, apiBindingPair.sourceApi(), apiBindingPair.targetApi(),
                        MappingTypeEnum.RESPONSE, responseFieldIdMap, taskLabel);
                responseFieldMappingDtoList.add(fieldMappingDto);
            }
            // ME-5 批次预加载：DTO 全量构造后一次批量查询规则与源字段，消除循环 getById
            TransformTaskMutationSupport.FieldMappingConfigBatch responseConfigBatch =
                    mutationSupport.preloadFieldMappingConfig(responseFieldMappingDtoList);
            for (TaskFieldMappingDTO fieldMappingDto : responseFieldMappingDtoList) {
                FieldMapping fieldMapping = new FieldMapping();
                mutationSupport.resetImportedFieldMapping(fieldMapping, responseDataMappingId, tenantId);
                mutationSupport.fillFieldMappingConfig(fieldMapping, fieldMappingDto, responseConfigBatch);
                finalFieldMappingList.add(fieldMapping);
            }
            mutationSupport.validateUniqueFieldMappings(taskLabel + "响应", responseFieldMappingDtoList);
            transformTask.setResponseMappingId(responseDataMappingId);
            finalDataMappingList.add(responseDataMapping);
        }
        transformTask.setStatus(taskExportVo.getStatus());
        ArgumentAssert.notNull(transformTask.getStatus(), taskLabel + "任务状态不能为空");
        transformTask.setMaxRetries(taskExportVo.getMaxRetries());
        ArgumentAssert.notNull(transformTask.getMaxRetries(), taskLabel + "最大重试次数不能为空");
        ArgumentAssert.isTrue(transformTask.getMaxRetries() >= 0, taskLabel + "最大重试次数不能小于0");
        finalTransformTaskList.add(transformTask);
    }

    private DataMapping toImportedDataMapping(TaskDataMappingExportVO exportVo,
                                              Long mappingId,
                                              String tenantId,
                                              MappingTypeEnum mappingType,
                                              Model model,
                                              String taskLabel) {
        DataMapping dataMapping = new DataMapping();
        dataMapping.setId(mappingId);
        dataMapping.setTenantId(tenantId);
        dataMapping.setModelCode(model.getCode());
        dataMapping.setMappingName(model.getName() + ("request".equals(mappingType.getCode()) ? "-请求字段映射" : "-响应字段映射"));
        dataMapping.setMappingType(mappingType.getCode());
        dataMapping.setStatus(exportVo.getStatus());
        ArgumentAssert.notNull(dataMapping.getStatus(), taskLabel + "映射状态不能为空");
        String importUser = mutationSupport.currentImportUser();
        dataMapping.setCreatedBy(importUser);
        dataMapping.setUpdatedBy(importUser);
        return dataMapping;
    }

    private TaskFieldMappingDTO toImportedFieldMappingDto(TaskFieldMappingExportVO exportVo,
                                                          Api sourceApi,
                                                          Api targetApi,
                                                          MappingTypeEnum mappingType,
                                                          Map<ApiFieldKey, Long> fieldIdMap,
                                                          String taskLabel) {
        ArgumentAssert.notNull(exportVo, taskLabel + "字段映射不能为空");
        ArgumentAssert.notEmpty(exportVo.getSourceFieldPath(), taskLabel + "源字段路径不能为空");
        ArgumentAssert.notEmpty(exportVo.getTargetFieldPath(), taskLabel + "目标字段路径不能为空");
        ArgumentAssert.notEmpty(exportVo.getMappingMode(), taskLabel + "取值模式不能为空");
        TaskFieldMappingDTO fieldMappingDto = new TaskFieldMappingDTO();
        fieldMappingDto.setMappingMode(exportVo.getMappingMode());
        fieldMappingDto.setStaticValue(exportVo.getStaticValue());
        fieldMappingDto.setValueMappingId(exportVo.getValueMappingId());
        fieldMappingDto.setDefaultRuleId(exportVo.getDefaultRuleId());
        fieldMappingDto.setConditionRuleId(exportVo.getConditionRuleId());
        fieldMappingDto.setComposeRuleId(exportVo.getComposeRuleId());
        fieldMappingDto.setTypeConversionRuleId(exportVo.getTypeConversionRuleId());
        fieldMappingDto.setTransformExpr(exportVo.getTransformExpr());
        if (MappingTypeEnum.REQUEST.equals(mappingType)) {
            fieldMappingDto.setSourceFieldId(resolveApiFieldId(
                    fieldIdMap, sourceApi, exportVo.getSourceFieldPath(),
                    taskLabel + "源API请求字段定义不存在"));
            fieldMappingDto.setTargetFieldId(resolveApiFieldId(
                    fieldIdMap, targetApi, exportVo.getTargetFieldPath(),
                    taskLabel + "目标API请求字段定义不存在"));
        } else {
            fieldMappingDto.setSourceFieldId(resolveApiFieldId(
                    fieldIdMap, sourceApi, exportVo.getSourceFieldPath(),
                    taskLabel + "源API响应字段定义不存在"));
            fieldMappingDto.setTargetFieldId(resolveApiFieldId(
                    fieldIdMap, targetApi, exportVo.getTargetFieldPath(),
                    taskLabel + "目标API响应字段定义不存在"));
        }
        return fieldMappingDto;
    }

    private void addApiFieldKey(Set<ApiFieldKey> fieldKeys, Api api, String fieldPath) {
        if (ObjectUtils.isNotEmpty(api) && ObjectUtils.isNotEmpty(api.getId()) && mutationSupport.hasText(fieldPath)) {
            fieldKeys.add(new ApiFieldKey(api.getId(), fieldPath));
        }
    }

    private Long resolveApiFieldId(Map<ApiFieldKey, Long> fieldIdMap,
                                   Api api,
                                   String fieldPath,
                                   String errorMessage) {
        ArgumentAssert.notNull(api, "数据资源不存在");
        ArgumentAssert.notEmpty(fieldPath, errorMessage);
        Long fieldId = fieldIdMap.get(new ApiFieldKey(api.getId(), fieldPath));
        ArgumentAssert.notNull(fieldId, errorMessage);
        return fieldId;
    }

    private Map<ApiFieldKey, Long> loadApiRequestFieldIds(Set<ApiFieldKey> fieldKeys) {
        if (CollectionUtils.isEmpty(fieldKeys)) {
            return Map.of();
        }
        List<Long> apiIds = fieldKeys.stream().map(ApiFieldKey::apiId).distinct().toList();
        List<String> fieldPaths = fieldKeys.stream().map(ApiFieldKey::fieldPath).distinct().toList();
        List<ApiRequestField> fieldList = apiRequestFieldRepository.list(new LambdaQueryWrapper<ApiRequestField>()
                .in(ApiRequestField::getApiId, apiIds)
                .in(ApiRequestField::getFieldPath, fieldPaths));
        return toApiFieldIdMap(fieldKeys, fieldList,
                ApiRequestField::getApiId, ApiRequestField::getFieldPath, ApiRequestField::getId,
                "API请求字段定义");
    }

    private Map<ApiFieldKey, Long> loadApiResponseFieldIds(Set<ApiFieldKey> fieldKeys) {
        if (CollectionUtils.isEmpty(fieldKeys)) {
            return Map.of();
        }
        List<Long> apiIds = fieldKeys.stream().map(ApiFieldKey::apiId).distinct().toList();
        List<String> fieldPaths = fieldKeys.stream().map(ApiFieldKey::fieldPath).distinct().toList();
        List<ApiResponseField> fieldList = apiResponseFieldRepository.list(new LambdaQueryWrapper<ApiResponseField>()
                .in(ApiResponseField::getApiId, apiIds)
                .in(ApiResponseField::getFieldPath, fieldPaths));
        return toApiFieldIdMap(fieldKeys, fieldList,
                ApiResponseField::getApiId, ApiResponseField::getFieldPath, ApiResponseField::getId,
                "API响应字段定义");
    }

    private <T> Map<ApiFieldKey, Long> toApiFieldIdMap(Set<ApiFieldKey> requestedKeys,
                                                       List<T> fieldList,
                                                       Function<T, Long> apiIdGetter,
                                                       Function<T, String> fieldPathGetter,
                                                       Function<T, Long> idGetter,
                                                       String fieldLabel) {
        Map<ApiFieldKey, List<T>> fieldGroupMap = fieldList.stream()
                .filter(field -> ObjectUtils.isNotEmpty(apiIdGetter.apply(field))
                        && mutationSupport.hasText(fieldPathGetter.apply(field))
                        && ObjectUtils.isNotEmpty(idGetter.apply(field)))
                .collect(Collectors.groupingBy(field ->
                        new ApiFieldKey(apiIdGetter.apply(field), fieldPathGetter.apply(field))));
        fieldGroupMap.forEach((fieldKey, fields) -> {
            if (fields.size() > 1) {
                throw new IllegalArgumentException(fieldLabel + "存在重复配置：apiId=" + fieldKey.apiId()
                        + ", fieldPath=" + fieldKey.fieldPath());
            }
        });
        return fieldGroupMap.entrySet().stream()
                .filter(entry -> requestedKeys.contains(entry.getKey()))
                .collect(Collectors.toMap(Map.Entry::getKey,
                        entry -> idGetter.apply(entry.getValue().get(0))));
    }

    private void saveImportedTransformTaskData(ImportedTransformTaskData importedData) {
        if (CollectionUtils.isNotEmpty(importedData.dataMappingList())) {
            dataMappingRepository.saveBatch(importedData.dataMappingList());
        }
        if (CollectionUtils.isNotEmpty(importedData.fieldMappingList())) {
            fieldMappingRepository.saveBatch(importedData.fieldMappingList());
        }
        if (CollectionUtils.isNotEmpty(importedData.transformTaskList())) {
            transformTaskRepository.saveOrUpdateBatch(importedData.transformTaskList());
        }
    }

    private List<TransformTask> clearImportedTaskMatches(List<TransformTask> transformTaskList) {
        List<TransformTask> removedTaskList = new ArrayList<>();
        for (TransformTask importedTask : transformTaskList) {
            List<TransformTask> matchedTaskList = transformTaskRepository.list(new LambdaQueryWrapper<TransformTask>()
                    .eq(TransformTask::getTenantId, importedTask.getTenantId())
                    .eq(TransformTask::getSourceAppId, importedTask.getSourceAppId())
                    .eq(TransformTask::getTargetAppId, importedTask.getTargetAppId())
                    .eq(TransformTask::getSourceModelCode, importedTask.getSourceModelCode())
                    .eq(TransformTask::getTargetModelCode, importedTask.getTargetModelCode()));
            if (CollectionUtils.isEmpty(matchedTaskList)) {
                continue;
            }
            TransformTask matchedTask = matchedTaskList.get(0);
            importedTask.setId(matchedTask.getId());
            importedTask.setTaskId(matchedTask.getTaskId());
            for (TransformTask oldTask : matchedTaskList) {
                mutationSupport.clearFieldMappingData(oldTask);
                removedTaskList.add(oldTask);
            }
            matchedTaskList.stream().skip(1).forEach(extraTask ->
                    transformTaskRepository.removeById(extraTask.getId()));
        }
        return removedTaskList;
    }

    private void registerImportedCacheInvalidation(List<TransformTask> originalTransformTaskList,
                                                   List<TransformTask> importedTransformTaskList,
                                                   List<Long> originalFieldMappingIds,
                                                   List<FieldMapping> importedFieldMappingList) {
        Set<TransformTaskCacheKey> taskCacheKeys = new LinkedHashSet<>();
        for (TransformTask transformTask : originalTransformTaskList) {
            taskCacheKeys.add(new TransformTaskCacheKey(transformTask.getSourceAppId(), transformTask.getSourceModelCode()));
        }
        Set<Long> fieldMappingIds = new LinkedHashSet<>(originalFieldMappingIds);
        importedFieldMappingList.forEach(fieldMapping -> fieldMappingIds.add(fieldMapping.getMappingId()));
        Runnable cacheInvalidation = () -> {
            importedTransformTaskList.forEach(transformTask ->
                    taskCacheKeys.add(new TransformTaskCacheKey(
                            transformTask.getSourceAppId(), transformTask.getSourceModelCode())));
            for (TransformTaskCacheKey taskCacheKey : taskCacheKeys) {
                mutationSupport.clearTransformTaskCacheQuietly(taskCacheKey.appId(), taskCacheKey.modelCode());
            }
            fieldMappingIds.forEach(mutationSupport::clearFieldMappingCacheQuietly);
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    cacheInvalidation.run();
                }
            });
        } else {
            cacheInvalidation.run();
        }
    }
}

/**
 * 单条导入任务的解析中间态。
 */
record ImportedTaskContext(TransformTaskExportVO exportVo,
                           String taskLabel,
                           TransformTask transformTask,
                           Model sourceModel,
                           Model targetModel,
                           ApiBindingPair apiBindingPair) {
}

/**
 * 一次导入解析得到的完整数据。
 */
record ImportedTransformTaskData(String tenantId,
                                 List<TransformTask> transformTaskList,
                                 List<DataMapping> dataMappingList,
                                 List<FieldMapping> fieldMappingList) {
}

/**
 * API字段定位键。
 */
record ApiFieldKey(Long apiId, String fieldPath) {
}
