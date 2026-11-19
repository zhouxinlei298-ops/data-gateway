package org.apollo.data.gateway.domain.service.task;

import cn.hutool.core.io.IoUtil;
import cn.hutool.core.util.IdUtil;
import com.alibaba.fastjson.JSONArray;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.json.JsonUtils;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.lock.annotation.DistributedLock;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.compress.utils.FileNameUtils;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.http.entity.ContentType;
import org.apollo.data.gateway.application.service.task.TransformTaskService;
import org.apollo.data.gateway.domain.convert.task.TransformTaskConvert;
import org.apollo.data.gateway.domain.model.dto.task.TaskFieldMappingDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskSaveDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.task.*;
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
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
import org.apollo.data.gateway.infrastructure.entity.api.Model;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.entity.mapping.DataMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.enums.ApiRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.MappingTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.mapping.*;
import org.apollo.data.gateway.infrastructure.framework.mapping.mode.MappingModePluginRegistry;
import org.apollo.data.gateway.infrastructure.framework.mapping.skeleton.RuleTemplateBindingContext;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.apollo.data.gateway.infrastructure.framework.importsupport.ImportLockFailureStrategy;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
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
 * <p>
 * 数据转换任务表 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TransformTaskServiceImpl implements TransformTaskService {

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
    private final ApiRepository apiRepository;
    private final ApplicationRepository applicationRepository;
    private final ModelRepository modelRepository;
    private final MappingRuleRepository mappingRuleRepository;
    private final MappingRuleConfigParser mappingRuleConfigParser;
    private final MappingRuleSkeletonProvider mappingRuleSkeletonProvider;
    private final MappingModePluginRegistry mappingModePluginRegistry;
    /**
     * 分页条件查询
     *
     * @param transformTaskDto: 数据转换任务表DTO对象
     * @param page:             分页入参
     * @return Page<TransformTaskVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<TransformTaskVO> page(Page<TransformTask> page, TransformTaskDTO transformTaskDto) {
        queryPageCheck(transformTaskDto);
        TransformTask transformTask = convertPageQueryTransformTask(transformTaskDto);
        QueryWrapper<TransformTask> queryWrapper = new QueryWrapper<>(transformTask);
        buildPageQueryWrapper(transformTask, queryWrapper);
        Page<TransformTask> transformTaskPage = transformTaskRepository.page(page, queryWrapper);
        return assignment(convertTransformTaskVoPage(transformTaskPage));
    }

    /**
     * 分页条件检查
     *
     * @param transformTaskDto: 数据转换任务表DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(TransformTaskDTO transformTaskDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param transformTaskDto: 数据转换任务表DTO对象
     * @return TransformTask
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private TransformTask convertPageQueryTransformTask(TransformTaskDTO transformTaskDto) {
        return TransformTaskConvert.INSTANCE.convertTransformTask(transformTaskDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param transformTask: 数据转换任务表
     * @param queryWrapper:  查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(TransformTask transformTask, QueryWrapper<TransformTask> queryWrapper) {
        queryWrapper.lambda()
                .orderByDesc(TransformTask::getCreatedAt)
                .orderByAsc(TransformTask::getSourceModelCode);
    }

    /**
     * 分页,增强返回参数追加
     *
     * @param transformTaskVoPage: 分页显示VO
     * @return Page<TransformTask>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<TransformTaskVO> assignment(Page<TransformTaskVO> transformTaskVoPage) {
        transformTaskVoPage.getRecords().forEach(transformTaskVo -> {
        });
        return transformTaskVoPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<TransformTask>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<TransformTaskVO> convertTransformTaskVoPage(Page<TransformTask> page) {
        return TransformTaskConvert.INSTANCE.convertTransformTaskVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param transformTaskDto: 数据转换任务表DTO对象
     * @return List<TransformTaskVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public List<TransformTaskVO> list(TransformTaskDTO transformTaskDto) {
        queryListCheck(transformTaskDto);
        TransformTask transformTask = convertTransformTaskListQuery(transformTaskDto);
        QueryWrapper<TransformTask> queryWrapper = new QueryWrapper<>(transformTask);
        buildListQueryWrapper(transformTask, queryWrapper);
        List<TransformTask> transformTaskList = transformTaskRepository.list(queryWrapper);
        List<TransformTaskVO> transformTaskVoList = convertTransformTaskVoList(transformTaskList);
        return assignment(transformTaskVoList);
    }

    /**
     * 集合条件检查
     *
     * @param transformTaskDto: 数据转换任务表DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(TransformTaskDTO transformTaskDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param transformTaskDto: 数据转换任务表DTO对象
     * @return Page<TransformTask>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private TransformTask convertTransformTaskListQuery(TransformTaskDTO transformTaskDto) {
        return TransformTaskConvert.INSTANCE.convertTransformTask(transformTaskDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param transformTask: 数据转换任务表
     * @param queryWrapper:  查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(TransformTask transformTask, QueryWrapper<TransformTask> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param transformTaskList: 数据转换任务表列表
     * @return List<TransformTaskVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<TransformTaskVO> convertTransformTaskVoList(List<TransformTask> transformTaskList) {
        return TransformTaskConvert.INSTANCE.convertTransformTaskVoList(transformTaskList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param transformTaskVoList: 数据转换任务表VO列表
     * @return List<TransformTask>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private List<TransformTaskVO> assignment(List<TransformTaskVO> transformTaskVoList) {
        transformTaskVoList.forEach(transformTaskVo -> {
        });
        return transformTaskVoList;
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return TransformTaskVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public TransformTaskVO getById(Long id) {
        TransformTask transformTask = transformTaskRepository.getById(id);
        TransformTaskVO transformTaskVo = convertTransformTaskVo(transformTask);
        return assignment(transformTaskVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param transformTask: 数据转换任务表
     * @return TransformTaskVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private TransformTaskVO convertTransformTaskVo(TransformTask transformTask) {
        return TransformTaskConvert.INSTANCE.convertTransformTaskVo(transformTask);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param transformTaskVo: 数据转换任务表VO
     * @return TransformTask
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private TransformTaskVO assignment(TransformTaskVO transformTaskVo) {
        if (ObjectUtils.isEmpty(transformTaskVo)) {
            return transformTaskVo;
        }
        Long requestMappingId = transformTaskVo.getRequestMappingId();
        if (ObjectUtils.isNotEmpty(requestMappingId)) {
            transformTaskVo.setRequestFieldMappingList(buildTaskFieldMapping(requestMappingId));
        }
        Long responseMappingId = transformTaskVo.getResponseMappingId();
        if (ObjectUtils.isNotEmpty(responseMappingId)) {
            transformTaskVo.setResponseFieldMappingList(buildTaskFieldMapping(responseMappingId));
        }
        return transformTaskVo;
    }

    /**
     * 组装任务字段映射列表
     *
     * @param mappingId 映射id
     * @return List<TaskFieldMappingVO>
     */
    private List<TaskFieldMappingVO> buildTaskFieldMapping(Long mappingId) {
        List<TaskFieldMappingVO> requestFieldMappingList = Lists.newArrayList();
        List<FieldMapping> fieldMappingList = fieldMappingRepository.listByMappingId(mappingId);
        for (FieldMapping fieldMapping : fieldMappingList) {
            TaskFieldMappingVO taskFieldMappingVo = new TaskFieldMappingVO();
            taskFieldMappingVo.setMappingMode(fieldMapping.getMappingMode());
            taskFieldMappingVo.setStaticValue(fieldMapping.getStaticValue());
            taskFieldMappingVo.setValueMappingId(fieldMapping.getValueMappingId());
            taskFieldMappingVo.setTransformExpr(fieldMapping.getTransformExpr());
            for (MappingRuleBindingSlot slot : MappingRuleBindingSlot.list()) {
                slot.setRuleId(taskFieldMappingVo, slot.ruleId(fieldMapping));
            }
            ApiRequestField sourceField = fieldMapping.getSourceField();
            if (ObjectUtils.isNotEmpty(sourceField)) {
                taskFieldMappingVo.setSourceFieldId(sourceField.getId());
                taskFieldMappingVo.setSourceFieldCode(sourceField.getFieldCode());
                taskFieldMappingVo.setSourceFieldName(sourceField.getFieldName());
            }
            ApiRequestField targetField = fieldMapping.getTargetField();
            if (ObjectUtils.isNotEmpty(targetField)) {
                taskFieldMappingVo.setTargetFieldId(targetField.getId());
                taskFieldMappingVo.setTargetFieldCode(targetField.getFieldCode());
                taskFieldMappingVo.setTargetFieldName(targetField.getFieldName());
            }
            requestFieldMappingList.add(taskFieldMappingVo);
        }
        return requestFieldMappingList;
    }

    /**
     * 新增数据转换任务表
     *
     * @param transformTaskSaveDto 数据转换任务表新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(TransformTaskSaveDTO transformTaskSaveDto) {
        saveCheck(transformTaskSaveDto);
        TransformTask transformTask = convertTransformTaskSaveModel(transformTaskSaveDto);
        // taskId由服务端生成，是任务实例与日志的全链路关联键，忽略入参中的任何携带值
        transformTask.setTaskId(IdUtil.objectId());
        String sourceAppId = transformTaskSaveDto.getSourceAppId();
        Application sourceApplication = applicationRepository.getByAppId(sourceAppId);
        ArgumentAssert.notNull(sourceApplication, "源应用不存在");
        assertApplicationTenant(sourceApplication, "源应用");
        transformTask.setSourceAppType(sourceApplication.getAppType());
        transformTask.setSourceAppName(sourceApplication.getAppName());
        String targetAppId = transformTaskSaveDto.getTargetAppId();
        Application targetApplication = applicationRepository.getByAppId(targetAppId);
        ArgumentAssert.notNull(targetApplication, "目标应用不存在");
        assertApplicationTenant(targetApplication, "目标应用");
        transformTask.setTargetAppType(targetApplication.getAppType());
        transformTask.setTargetAppName(targetApplication.getAppName());
        ApiBindingPair apiBindingPair = resolveTaskApis(
                sourceAppId,
                transformTaskSaveDto.getSourceModelCode(),
                targetAppId,
                transformTaskSaveDto.getTargetModelCode());
        transformTask.setSourceApiId(apiBindingPair.sourceApi().getId());
        transformTask.setTargetApiId(apiBindingPair.targetApi().getId());
        Model sourceModel = resolveApiModel(sourceApplication.getAppType(), transformTaskSaveDto.getSourceModelCode(), "源模型不存在");
        Model targetModel = resolveApiModel(targetApplication.getAppType(), transformTaskSaveDto.getTargetModelCode(), "目标模型不存在");
        transformTask.setSourceModelCode(sourceModel.getCode());
        transformTask.setSourceModelName(sourceModel.getName());
        transformTask.setTargetModelCode(targetModel.getCode());
        transformTask.setTargetModelName(targetModel.getName());

        List<DataMapping> dataMappingList = Lists.newArrayList();
        List<FieldMapping> fieldMappingList = Lists.newArrayList();
        if (Boolean.TRUE.equals(transformTask.getRequestTransform())) {
            long requestMappingId = IdUtil.getSnowflakeNextId();
            DataMapping dataMapping = new DataMapping();
            dataMapping.setId(requestMappingId);
            dataMapping.setModelCode(sourceModel.getCode());
            dataMapping.setMappingName(sourceModel.getName() + "-请求字段映射");
            dataMapping.setMappingType(MappingTypeEnum.REQUEST.getCode());
            dataMappingList.add(dataMapping);
            transformTask.setRequestMappingId(requestMappingId);
            List<TaskFieldMappingDTO> requestFieldMappingList = transformTaskSaveDto.getRequestFieldMappingList();
            ArgumentAssert.notEmpty(requestFieldMappingList, "请求字段映射列表不能为空");
            validateUniqueFieldMappings("请求", requestFieldMappingList);
            validateFieldMappingOwnership(requestFieldMappingList, apiBindingPair.sourceApi(),
                    apiBindingPair.targetApi(), MappingTypeEnum.REQUEST, "请求");
            for (TaskFieldMappingDTO taskFieldMappingDto : requestFieldMappingList) {
                FieldMapping fieldMapping = new FieldMapping();
                fieldMapping.setMappingId(requestMappingId);
                fillFieldMappingConfig(fieldMapping, taskFieldMappingDto);
                fieldMappingList.add(fieldMapping);
            }
        }
        if (Boolean.TRUE.equals(transformTask.getResponseTransform())) {
            long responseMappingId = IdUtil.getSnowflakeNextId();
            DataMapping dataMapping = new DataMapping();
            dataMapping.setId(responseMappingId);
            dataMapping.setModelCode(targetModel.getCode());
            dataMapping.setMappingName(targetModel.getName() + "-响应字段映射");
            dataMapping.setMappingType(MappingTypeEnum.RESPONSE.getCode());
            dataMappingList.add(dataMapping);
            transformTask.setResponseMappingId(responseMappingId);
            List<TaskFieldMappingDTO> responseFieldMappingList = transformTaskSaveDto.getResponseFieldMappingList();
            ArgumentAssert.notEmpty(responseFieldMappingList, "响应字段映射列表不能为空");
            validateUniqueFieldMappings("响应", responseFieldMappingList);
            validateFieldMappingOwnership(responseFieldMappingList, apiBindingPair.sourceApi(),
                    apiBindingPair.targetApi(), MappingTypeEnum.RESPONSE, "响应");
            for (TaskFieldMappingDTO taskFieldMappingDto : responseFieldMappingList) {
                FieldMapping fieldMapping = new FieldMapping();
                fieldMapping.setMappingId(responseMappingId);
                fillFieldMappingConfig(fieldMapping, taskFieldMappingDto);
                fieldMappingList.add(fieldMapping);
            }
        }

        if (CollectionUtils.isNotEmpty(dataMappingList)) {
            dataMappingRepository.saveBatch(dataMappingList);
        }

        if (CollectionUtils.isNotEmpty(fieldMappingList)) {
            fieldMappingRepository.saveBatch(fieldMappingList);
        }
        boolean saved = transformTaskRepository.save(transformTask);
        if (saved) {
            registerTaskCacheInvalidation(null, transformTask, null);
        }
        return saved;
    }

    /**
     * 保存检查
     *
     * @param transformTaskSaveDto: 数据转换任务表保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(TransformTaskSaveDTO transformTaskSaveDto) {
        ArgumentAssert.notEmpty(transformTaskSaveDto.getSourceAppId(), "源应用不能为空");
        ArgumentAssert.notEmpty(transformTaskSaveDto.getTargetAppId(), "目标应用不能为空");
        ArgumentAssert.notEmpty(transformTaskSaveDto.getSourceModelCode(), "源模型不能为空");
        ArgumentAssert.notEmpty(transformTaskSaveDto.getTargetModelCode(), "目标模型不能为空");
        validateTargetParamRuleSchema(transformTaskSaveDto.getTargetParamRuleSchema(), "任务");
        validateMaxRetries(transformTaskSaveDto.getMaxRetries());
        // 业务键查重：同一对源/目标模型编码的转换任务重复创建会在数据面重复推送下游
        long count = transformTaskRepository.count(new LambdaQueryWrapper<TransformTask>()
                .eq(TransformTask::getSourceAppId, transformTaskSaveDto.getSourceAppId())
                .eq(TransformTask::getSourceModelCode, transformTaskSaveDto.getSourceModelCode())
                .eq(TransformTask::getTargetAppId, transformTaskSaveDto.getTargetAppId())
                .eq(TransformTask::getTargetModelCode, transformTaskSaveDto.getTargetModelCode()));
        ArgumentAssert.isTrue(count == 0, "源【{}/{}】到目标【{}/{}】的转换任务已存在，不允许重复创建",
                transformTaskSaveDto.getSourceAppId(), transformTaskSaveDto.getSourceModelCode(),
                transformTaskSaveDto.getTargetAppId(), transformTaskSaveDto.getTargetModelCode());
    }

    private ApiBindingPair resolveTaskApis(String sourceAppId,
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

    private Model resolveApiModel(String appType, String modelCode, String errorMessage) {
        Model model = modelRepository.getByCode(appType, modelCode);
        ArgumentAssert.notNull(model, errorMessage);
        return model;
    }

    /**
     * 新增模型转换
     *
     * @param transformTaskSaveDto: 数据转换任务表保存Dto
     * @return TransformTask
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private TransformTask convertTransformTaskSaveModel(TransformTaskSaveDTO transformTaskSaveDto) {
        return TransformTaskConvert.INSTANCE.convertTransformTask(transformTaskSaveDto);
    }

    /**
     * 修改数据转换任务表
     *
     * @param transformTaskUpdateDto 数据转换任务表修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(TransformTaskUpdateDTO transformTaskUpdateDto) {
        TransformTask originalTransformTask = getExistingTransformTask(transformTaskUpdateDto.getId());
        updateCheck(transformTaskUpdateDto, originalTransformTask);
        TransformTask transformTask = convertUpdateTransformTaskModel(transformTaskUpdateDto);
        String sourceAppId = transformTaskUpdateDto.getSourceAppId();
        Application sourceApplication = applicationRepository.getByAppId(sourceAppId);
        ArgumentAssert.notNull(sourceApplication, "源应用不存在");
        assertApplicationTenant(sourceApplication, "源应用");
        transformTask.setSourceAppType(sourceApplication.getAppType());
        transformTask.setSourceAppName(sourceApplication.getAppName());
        String targetAppId = transformTaskUpdateDto.getTargetAppId();
        Application targetApplication = applicationRepository.getByAppId(targetAppId);
        ArgumentAssert.notNull(targetApplication, "目标应用不存在");
        assertApplicationTenant(targetApplication, "目标应用");
        transformTask.setTargetAppType(targetApplication.getAppType());
        transformTask.setTargetAppName(targetApplication.getAppName());
        ApiBindingPair apiBindingPair = resolveTaskApis(
                sourceAppId,
                transformTaskUpdateDto.getSourceModelCode(),
                targetAppId,
                transformTaskUpdateDto.getTargetModelCode());
        transformTask.setSourceApiId(apiBindingPair.sourceApi().getId());
        transformTask.setTargetApiId(apiBindingPair.targetApi().getId());
        Model sourceModel = resolveApiModel(sourceApplication.getAppType(), transformTaskUpdateDto.getSourceModelCode(), "源模型不存在");
        Model targetModel = resolveApiModel(targetApplication.getAppType(), transformTaskUpdateDto.getTargetModelCode(), "目标模型不存在");
        transformTask.setSourceModelCode(sourceModel.getCode());
        transformTask.setSourceModelName(sourceModel.getName());
        transformTask.setTargetModelCode(targetModel.getCode());
        transformTask.setTargetModelName(targetModel.getName());

        List<DataMapping> dataMappingList = Lists.newArrayList();
        List<FieldMapping> fieldMappingList = Lists.newArrayList();
        if (Boolean.TRUE.equals(transformTask.getRequestTransform())) {
            long requestMappingId = IdUtil.getSnowflakeNextId();
            DataMapping dataMapping = new DataMapping();
            dataMapping.setId(requestMappingId);
            dataMapping.setModelCode(sourceModel.getCode());
            dataMapping.setMappingName(sourceModel.getName() + "-请求字段映射");
            dataMapping.setMappingType(MappingTypeEnum.REQUEST.getCode());
            dataMappingList.add(dataMapping);
            transformTask.setRequestMappingId(requestMappingId);
            List<TaskFieldMappingDTO> requestFieldMappingList = transformTaskUpdateDto.getRequestFieldMappingList();
            ArgumentAssert.notEmpty(requestFieldMappingList, "请求字段映射列表不能为空");
            validateUniqueFieldMappings("请求", requestFieldMappingList);
            validateFieldMappingOwnership(requestFieldMappingList, apiBindingPair.sourceApi(),
                    apiBindingPair.targetApi(), MappingTypeEnum.REQUEST, "请求");
            for (TaskFieldMappingDTO taskFieldMappingDto : requestFieldMappingList) {
                FieldMapping fieldMapping = new FieldMapping();
                fieldMapping.setMappingId(requestMappingId);
                fillFieldMappingConfig(fieldMapping, taskFieldMappingDto);
                fieldMappingList.add(fieldMapping);
            }
        } else {
            // 关闭请求转换时清空映射配置ID，避免悬空外键指向已被 clearFieldMappingData 删除的记录
            transformTask.setRequestMappingId(null);
        }
        if (Boolean.TRUE.equals(transformTask.getResponseTransform())) {
            long responseMappingId = IdUtil.getSnowflakeNextId();
            DataMapping dataMapping = new DataMapping();
            dataMapping.setId(responseMappingId);
            dataMapping.setModelCode(targetModel.getCode());
            dataMapping.setMappingName(targetModel.getName() + "-响应字段映射");
            dataMapping.setMappingType(MappingTypeEnum.RESPONSE.getCode());
            dataMappingList.add(dataMapping);
            transformTask.setResponseMappingId(responseMappingId);
            List<TaskFieldMappingDTO> responseFieldMappingList = transformTaskUpdateDto.getResponseFieldMappingList();
            ArgumentAssert.notEmpty(responseFieldMappingList, "响应字段映射列表不能为空");
            validateUniqueFieldMappings("响应", responseFieldMappingList);
            validateFieldMappingOwnership(responseFieldMappingList, apiBindingPair.sourceApi(),
                    apiBindingPair.targetApi(), MappingTypeEnum.RESPONSE, "响应");
            for (TaskFieldMappingDTO taskFieldMappingDto : responseFieldMappingList) {
                FieldMapping fieldMapping = new FieldMapping();
                fieldMapping.setMappingId(responseMappingId);
                fillFieldMappingConfig(fieldMapping, taskFieldMappingDto);
                fieldMappingList.add(fieldMapping);
            }
        } else {
            // 关闭响应转换时清空映射配置ID，避免悬空外键指向已被 clearFieldMappingData 删除的记录
            transformTask.setResponseMappingId(null);
        }

        // 全部校验通过后才删除旧映射数据：校验失败路径不产生无效DELETE与事务回滚开销
        clearFieldMappingData(originalTransformTask);
        if (CollectionUtils.isNotEmpty(dataMappingList)) {
            dataMappingRepository.saveBatch(dataMappingList);
        }

        if (CollectionUtils.isNotEmpty(fieldMappingList)) {
            fieldMappingRepository.saveBatch(fieldMappingList);
        }
        LambdaUpdateWrapper<TransformTask> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(transformTask, lambdaUpdateWrapper);
        boolean updated = transformTaskRepository.update(transformTask, lambdaUpdateWrapper);
        if (updated) {
            // 新旧两组业务键的缓存一并延后到事务提交后失效，避免提交前并发读回填脏缓存
            registerTaskCacheInvalidation(originalTransformTask, transformTask, mappingIdsOf(originalTransformTask));
        }
        return updated;
    }

    /**
     * 填充任务字段映射中的 FieldMapping 级配置。
     */
    private void fillFieldMappingConfig(FieldMapping fieldMapping, TaskFieldMappingDTO taskFieldMappingDto) {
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
                        .toList()));
    }

    private String buildMappingRuleSnapshot(TaskFieldMappingDTO taskFieldMappingDto,
                                            MappingModeEnum mappingMode,
                                            List<MappingRuleBindingSlot.RuleBinding> ruleBindings) {
        MappingRuleConfig ruleConfig = mappingRuleConfigParser.parse(taskFieldMappingDto.getTransformExpr());
        for (MappingRuleBindingSlot.RuleBinding ruleBinding : ruleBindings) {
            if (!ruleBinding.hasRule()) {
                mappingRuleSkeletonProvider.mergeRuleConfig(ruleBinding.ruleType(), ruleConfig, new MappingRuleConfig());
            }
        }
        boolean ruleSnapshotApplied = false;
        for (MappingRuleBindingSlot.RuleBinding ruleBinding : ruleBindings) {
            if (ruleBinding.hasRule()) {
                MappingRule mappingRule = getMappingRule(ruleBinding.ruleId());
                mergeTemplateRule(ruleBinding.ruleType(), ruleConfig, mappingRule, taskFieldMappingDto.getSourceFieldId());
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

    private MappingRule getMappingRule(Long ruleId) {
        MappingRule mappingRule = mappingRuleRepository.getById(ruleId);
        ArgumentAssert.notNull(mappingRule, "映射通用规则不存在");
        return mappingRule;
    }

    private void mergeTemplateRule(MappingRuleType ruleType,
                                   MappingRuleConfig bindingRuleConfig,
                                   MappingRule templateRule,
                                   Long sourceFieldId) {
        MappingRuleConfig templateRuleConfig = mappingRuleConfigParser.parseRule(templateRule, ruleType);
        mappingRuleSkeletonProvider.mergeTemplateRule(
                ruleType,
                bindingRuleConfig,
                templateRuleConfig,
                new RuleTemplateBindingContext(readRuleNode(templateRule), sourceFieldPath(sourceFieldId)));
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

    private String sourceFieldPath(Long sourceFieldId) {
        if (sourceFieldId == null) {
            return null;
        }
        ApiRequestField sourceField = apiRequestFieldRepository.getById(sourceFieldId);
        return sourceField == null ? null : sourceField.getFieldPath();
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private void validateUniqueFieldMappings(String label, List<TaskFieldMappingDTO> fieldMappingList) {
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
     * 更新检查
     *
     * @param transformTaskUpdateDto: 数据转换任务表更新对象
     * @param originalTransformTask:  库中原任务记录
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(TransformTaskUpdateDTO transformTaskUpdateDto, TransformTask originalTransformTask) {
        ArgumentAssert.notEmpty(transformTaskUpdateDto.getSourceAppId(), "源应用不能为空");
        ArgumentAssert.notEmpty(transformTaskUpdateDto.getTargetAppId(), "目标应用不能为空");
        ArgumentAssert.notEmpty(transformTaskUpdateDto.getSourceModelCode(), "源模型不能为空");
        ArgumentAssert.notEmpty(transformTaskUpdateDto.getTargetModelCode(), "目标模型不能为空");
        // taskId是任务实例与日志的全链路关联键，修改会导致历史实例失联，禁止变更
        if (hasText(transformTaskUpdateDto.getTaskId())) {
            ArgumentAssert.isTrue(originalTransformTask.getTaskId().equals(transformTaskUpdateDto.getTaskId()),
                    "taskId不允许修改");
        }
        validateTargetParamRuleSchema(transformTaskUpdateDto.getTargetParamRuleSchema(), "任务");
        validateMaxRetries(transformTaskUpdateDto.getMaxRetries());
        // 业务键查重：改到已有任务的源/目标组合会产生重复推送，排除自身
        long count = transformTaskRepository.count(new LambdaQueryWrapper<TransformTask>()
                .ne(TransformTask::getId, originalTransformTask.getId())
                .eq(TransformTask::getSourceAppId, transformTaskUpdateDto.getSourceAppId())
                .eq(TransformTask::getSourceModelCode, transformTaskUpdateDto.getSourceModelCode())
                .eq(TransformTask::getTargetAppId, transformTaskUpdateDto.getTargetAppId())
                .eq(TransformTask::getTargetModelCode, transformTaskUpdateDto.getTargetModelCode()));
        ArgumentAssert.isTrue(count == 0, "源【{}/{}】到目标【{}/{}】的转换任务已存在，不允许重复使用",
                transformTaskUpdateDto.getSourceAppId(), transformTaskUpdateDto.getSourceModelCode(),
                transformTaskUpdateDto.getTargetAppId(), transformTaskUpdateDto.getTargetModelCode());
    }

    /**
     * 获取存在性有保障的原任务记录。
     *
     * @param id 任务主键
     * @return 库中原任务记录
     */
    private TransformTask getExistingTransformTask(Long id) {
        ArgumentAssert.notNull(id, "id不能为空");
        TransformTask transformTask = transformTaskRepository.getById(id);
        ArgumentAssert.notNull(transformTask, "数据转换任务不存在");
        return transformTask;
    }

    /**
     * 校验最大重试次数范围。
     *
     * @param maxRetries 最大重试次数
     */
    private void validateMaxRetries(Integer maxRetries) {
        if (maxRetries != null) {
            ArgumentAssert.isTrue(maxRetries >= 0, "最大重试次数不能小于0");
        }
    }

    /**
     * 断言应用归属当前租户上下文，阻断跨租户引用通道。
     *
     * @param application 应用记录
     * @param label       错误提示中的应用角色描述
     */
    private void assertApplicationTenant(Application application, String label) {
        String currentTenantId = RequestLocalContextHolder.getTenantId();
        ArgumentAssert.notEmpty(currentTenantId, "租户上下文不能为空");
        ArgumentAssert.isTrue(Objects.equals(application.getTenantId(), currentTenantId),
                label + "【{}】不属于当前租户", application.getAppId());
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
     * 注册事务提交后的缓存失效：新旧业务键与被删除的旧映射ID，失败仅记录日志不阻断业务。
     *
     * @param originalTransformTask 更新前的原任务记录（save传null）
     * @param transformTask         本次写入的任务记录
     * @param originalMappingIds    被删除的旧映射配置ID（可为null）
     */
    private void registerTaskCacheInvalidation(TransformTask originalTransformTask,
                                               TransformTask transformTask,
                                               List<Long> originalMappingIds) {
        Set<TransformTaskCacheKey> taskCacheKeys = new LinkedHashSet<>();
        if (originalTransformTask != null) {
            taskCacheKeys.add(new TransformTaskCacheKey(
                    originalTransformTask.getSourceAppId(), originalTransformTask.getSourceModelCode()));
        }
        if (transformTask != null) {
            taskCacheKeys.add(new TransformTaskCacheKey(
                    transformTask.getSourceAppId(), transformTask.getSourceModelCode()));
        }
        Runnable cacheInvalidation = () -> {
            taskCacheKeys.forEach(taskCacheKey -> clearTransformTaskCacheQuietly(
                    taskCacheKey.appId(), taskCacheKey.modelCode()));
            if (CollectionUtils.isNotEmpty(originalMappingIds)) {
                originalMappingIds.forEach(this::clearFieldMappingCacheQuietly);
            }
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

    /**
     * 收集任务记录上的非空映射配置ID。
     *
     * @param transformTask 任务记录
     * @return 非空映射配置ID列表
     */
    private List<Long> mappingIdsOf(TransformTask transformTask) {
        return Stream.of(transformTask.getRequestMappingId(), transformTask.getResponseMappingId())
                .filter(Objects::nonNull)
                .toList();
    }

    /**
     * 构建修改条件
     *
     * @param transformTask: 数据转换任务表
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(TransformTask transformTask, LambdaUpdateWrapper<TransformTask> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(TransformTask::getId, transformTask.getId());
        // mappingId 在关闭转换时会被置为 null，需显式 set 以绕过默认 NOT_NULL 字段策略
        updateWrapper.set(TransformTask::getRequestMappingId, transformTask.getRequestMappingId());
        updateWrapper.set(TransformTask::getResponseMappingId, transformTask.getResponseMappingId());
    }

    /**
     * 修改模型转换
     *
     * @param transformTaskUpdateDto: 数据转换任务表更新对象
     * @return TransformTask
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public TransformTask convertUpdateTransformTaskModel(TransformTaskUpdateDTO transformTaskUpdateDto) {
        ArgumentAssert.notNull(transformTaskUpdateDto.getId(), "id不能为空");
        TransformTask transformTask = TransformTaskConvert.INSTANCE.convertTransformTask(transformTaskUpdateDto);
        // taskId由服务端生成且为全链路关联键：实体置null使UPDATE跳过task_id列，DTO携带值不会回写
        transformTask.setTaskId(null);
        return transformTask;
    }

    /**
     * 删除
     *
     * @param id: id
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        TransformTask transformTask = transformTaskRepository.getById(id);
        if (ObjectUtils.isNotEmpty(transformTask)) {
            clearFieldMappingData(transformTask);
            boolean removed = transformTaskRepository.removeById(id);
            if (removed) {
                registerTaskCacheInvalidation(transformTask, null, mappingIdsOf(transformTask));
            }
            return removed;
        }
        return Boolean.TRUE;
    }

    /**
     * 删除数据映射
     *
     * @param transformTask 数据转换任务表
     */
    private void clearFieldMappingData(TransformTask transformTask) {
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

    private void resetImportedFieldMapping(FieldMapping fieldMapping, Long mappingId, String tenantId) {
        fieldMapping.setId(null);
        fieldMapping.setMappingId(mappingId);
        fieldMapping.setTenantId(tenantId);
        String importUser = currentImportUser();
        fieldMapping.setCreatedBy(importUser);
        fieldMapping.setCreatedAt(null);
        fieldMapping.setUpdatedBy(importUser);
        fieldMapping.setUpdatedAt(null);
    }

    private String currentImportUser() {
        String account = RequestLocalContextHolder.getAccount();
        if (hasText(account)) {
            return account;
        }
        String name = RequestLocalContextHolder.getName();
        return hasText(name) ? name : "system";
    }

    private ImportedTransformTaskData buildImportedTransformTaskData(MultipartFile multipartFile) throws IOException {
        validateImportFile(multipartFile);
        String apiJson = IoUtil.read(multipartFile.getInputStream(), StandardCharsets.UTF_8);
        List<TransformTaskExportVO> transformTaskExportVoList = JSONArray.parseArray(apiJson, TransformTaskExportVO.class);
        ArgumentAssert.notEmpty(transformTaskExportVoList, "导入数据不能为空");
        ArgumentAssert.isTrue(transformTaskExportVoList.size() <= MAX_IMPORT_TASK_COUNT,
                "导入任务数量不能超过" + MAX_IMPORT_TASK_COUNT + "条");
        validateUniqueImportedTasks(transformTaskExportVoList);
        List<TransformTask> finalTransformTaskList = Lists.newArrayList();
        List<DataMapping> finalDataMappingList = Lists.newArrayList();
        List<FieldMapping> finalFieldMappingList = Lists.newArrayList();
        String tenantId = RequestLocalContextHolder.getTenantId();
        ArgumentAssert.notEmpty(tenantId, "租户上下文不能为空");
        List<String> appTypeList = Stream.concat(
                        transformTaskExportVoList.stream().map(TransformTaskExportVO::getSourceAppType),
                        transformTaskExportVoList.stream().map(TransformTaskExportVO::getTargetAppType))
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        List<Application> applicationList = applicationRepository.listByAppTypeList(appTypeList);
        Map<String, Application> applicationMap = applicationList.stream().collect(Collectors.toMap(
                Application::getAppType, Function.identity(), (k1, k2) -> {
                    throw new IllegalArgumentException("应用类型存在重复配置：" + k1.getAppType());
                }));
        List<ImportedTaskContext> taskContextList = new ArrayList<>();
        Set<ApiFieldKey> requestFieldKeys = new HashSet<>();
        Set<ApiFieldKey> responseFieldKeys = new HashSet<>();
        for (int index = 0; index < transformTaskExportVoList.size(); index++) {
            TransformTaskExportVO taskExportVo = transformTaskExportVoList.get(index);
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
            Model sourceModel = resolveApiModel(sourceAppType, taskExportVo.getSourceModelCode(), taskLabel + "源模型不存在");
            transformTask.setSourceModelCode(sourceModel.getCode());
            transformTask.setSourceModelName(sourceModel.getName());
            String targetAppType = taskExportVo.getTargetAppType();
            Application targetApplication = applicationMap.get(targetAppType);
            ArgumentAssert.notNull(targetApplication, taskLabel + "目标应用不存在");
            transformTask.setTargetAppId(targetApplication.getAppId());
            transformTask.setTargetAppType(targetApplication.getAppType());
            transformTask.setTargetAppName(targetApplication.getAppName());
            Model targetModel = resolveApiModel(targetAppType, taskExportVo.getTargetModelCode(), taskLabel + "目标模型不存在");
            transformTask.setTargetModelCode(targetModel.getCode());
            transformTask.setTargetModelName(targetModel.getName());
            ApiBindingPair apiBindingPair = resolveTaskApis(
                    sourceApplication.getAppId(),
                    taskExportVo.getSourceModelCode(),
                    targetApplication.getAppId(),
                    taskExportVo.getTargetModelCode());
            transformTask.setSourceApiId(apiBindingPair.sourceApi().getId());
            transformTask.setTargetApiId(apiBindingPair.targetApi().getId());
            transformTask.setTargetParamRuleSchema(taskExportVo.getTargetParamRuleSchema());
            ArgumentAssert.notEmpty(transformTask.getTargetParamRuleSchema(), taskLabel + "目标入参规则不能为空");
            validateTargetParamRuleSchema(transformTask.getTargetParamRuleSchema(), taskLabel);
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

        Map<ApiFieldKey, Long> requestFieldIdMap = loadApiRequestFieldIds(requestFieldKeys);
        Map<ApiFieldKey, Long> responseFieldIdMap = loadApiResponseFieldIds(responseFieldKeys);
        for (int index = 0; index < taskContextList.size(); index++) {
            ImportedTaskContext taskContext = taskContextList.get(index);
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
                ArgumentAssert.notEmpty(requestFieldMappingList, taskLabel + "请求字段映射列表不能为空");
                ArgumentAssert.isTrue(requestFieldMappingList.size() <= MAX_IMPORT_FIELD_MAPPING_COUNT,
                        taskLabel + "请求字段映射数量不能超过" + MAX_IMPORT_FIELD_MAPPING_COUNT + "条");
                List<TaskFieldMappingDTO> requestFieldMappingDtoList = Lists.newArrayList();
                for (TaskFieldMappingExportVO fieldMappingExportVo : requestFieldMappingList) {
                    TaskFieldMappingDTO fieldMappingDto = toImportedFieldMappingDto(
                            fieldMappingExportVo, apiBindingPair.sourceApi(), apiBindingPair.targetApi(),
                            MappingTypeEnum.REQUEST, requestFieldIdMap, taskLabel);
                    FieldMapping fieldMapping = new FieldMapping();
                    resetImportedFieldMapping(fieldMapping, requestDataMappingId, tenantId);
                    fillFieldMappingConfig(fieldMapping, fieldMappingDto);
                    requestFieldMappingDtoList.add(fieldMappingDto);
                    finalFieldMappingList.add(fieldMapping);
                }
                validateUniqueFieldMappings(taskLabel + "请求", requestFieldMappingDtoList);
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
                ArgumentAssert.notEmpty(responseFieldMappingList, taskLabel + "响应字段映射列表不能为空");
                ArgumentAssert.isTrue(responseFieldMappingList.size() <= MAX_IMPORT_FIELD_MAPPING_COUNT,
                        taskLabel + "响应字段映射数量不能超过" + MAX_IMPORT_FIELD_MAPPING_COUNT + "条");
                List<TaskFieldMappingDTO> responseFieldMappingDtoList = Lists.newArrayList();
                for (TaskFieldMappingExportVO fieldMappingExportVo : responseFieldMappingList) {
                    TaskFieldMappingDTO fieldMappingDto = toImportedFieldMappingDto(
                            fieldMappingExportVo, apiBindingPair.sourceApi(), apiBindingPair.targetApi(),
                            MappingTypeEnum.RESPONSE, responseFieldIdMap, taskLabel);
                    FieldMapping fieldMapping = new FieldMapping();
                    resetImportedFieldMapping(fieldMapping, responseDataMappingId, tenantId);
                    fillFieldMappingConfig(fieldMapping, fieldMappingDto);
                    responseFieldMappingDtoList.add(fieldMappingDto);
                    finalFieldMappingList.add(fieldMapping);
                }
                validateUniqueFieldMappings(taskLabel + "响应", responseFieldMappingDtoList);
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
        return new ImportedTransformTaskData(tenantId, finalTransformTaskList, finalDataMappingList, finalFieldMappingList);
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
        ArgumentAssert.notEmpty(taskExportVo.getSourceModelCode(), taskLabel + "源模型不能为空");
        ArgumentAssert.notEmpty(taskExportVo.getTargetAppType(), taskLabel + "目标应用不能为空");
        ArgumentAssert.notEmpty(taskExportVo.getTargetModelCode(), taskLabel + "目标模型不能为空");
        ArgumentAssert.notNull(taskExportVo.getRequestTransform(), taskLabel + "请求数据转换不能为空");
        ArgumentAssert.notNull(taskExportVo.getRequestShouldReEncrypt(), taskLabel + "目标请求加密配置不能为空");
        ArgumentAssert.notNull(taskExportVo.getResponseShouldReEncrypt(), taskLabel + "响应数据加密配置不能为空");
        ArgumentAssert.notNull(taskExportVo.getResponseTransform(), taskLabel + "响应数据转换不能为空");
    }

    private void validateTargetParamRuleSchema(String targetParamRuleSchema, String taskLabel) {
        try {
            JsonNode jsonNode = DataMappingRequestResolver.OBJECT_MAPPER.readTree(targetParamRuleSchema);
            ArgumentAssert.notNull(jsonNode, taskLabel + "目标入参规则必须是JSON对象");
            ArgumentAssert.isTrue(jsonNode.isObject(), taskLabel + "目标入参规则必须是JSON对象");
        } catch (Exception ex) {
            throw new IllegalArgumentException(taskLabel + "目标入参规则JSON非法", ex);
        }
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
        String importUser = currentImportUser();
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
        if (ObjectUtils.isNotEmpty(api) && ObjectUtils.isNotEmpty(api.getId()) && hasText(fieldPath)) {
            fieldKeys.add(new ApiFieldKey(api.getId(), fieldPath));
        }
    }

    private Long resolveApiFieldId(Map<ApiFieldKey, Long> fieldIdMap,
                                   Api api,
                                   String fieldPath,
                                   String errorMessage) {
        ArgumentAssert.notNull(api, "API接口不存在");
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
                        && hasText(fieldPathGetter.apply(field))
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
                clearFieldMappingData(oldTask);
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
                clearTransformTaskCacheQuietly(taskCacheKey.appId(), taskCacheKey.modelCode());
            }
            fieldMappingIds.forEach(this::clearFieldMappingCacheQuietly);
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

    private void clearTransformTaskCacheQuietly(String appId, String modelCode) {
        try {
            transformTaskRepository.clearTransformTaskListCache(appId, modelCode);
        } catch (Exception ex) {
            log.error("导入提交后清理任务缓存失败：appId={}, modelCode={}", appId, modelCode, ex);
        }
    }

    private void clearFieldMappingCacheQuietly(Long mappingId) {
        try {
            fieldMappingRepository.clearFieldMappingCache(mappingId);
        } catch (Exception ex) {
            log.error("导入提交后清理字段映射缓存失败：mappingId={}", mappingId, ex);
        }
    }

    /**
     * JSON任务配置导入；导入方式为空时默认覆盖导入。
     *
     * @param multipartFile JSON配置文件
     * @param importMode    FULL_COVER / UPDATE_COVER，为空时默认 UPDATE_COVER
     * @return Boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @DistributedLock(
            name = "transform-task-import",
            keys = "T(com.github.sparkzxl.core.context.RequestLocalContextHolder).getTenantId()",
            expire = 360_000,
            acquireTimeout = 3_000,
            failureStrategy = ImportLockFailureStrategy.class
    )
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public Boolean importExcel(MultipartFile multipartFile, String importMode) throws IOException {
        String tenantId = RequestLocalContextHolder.getTenantId();
        ArgumentAssert.notEmpty(tenantId, "租户上下文不能为空");
        String normalizedImportMode = ObjectUtils.isEmpty(importMode) ? IMPORT_MODE_UPDATE_COVER : importMode;
        ArgumentAssert.isTrue(IMPORT_MODE_FULL_COVER.equals(normalizedImportMode)
                || IMPORT_MODE_UPDATE_COVER.equals(normalizedImportMode), "导入方式不正确");
        return switch (normalizedImportMode) {
            case IMPORT_MODE_UPDATE_COVER -> doImportExcelCoverTask(multipartFile);
            default -> doImportExcelFullCover(multipartFile);
        };
    }

    /**
     * JSON任务配置覆盖导入，只覆盖导入文件中的任务。
     *
     * @param multipartFile JSON配置文件
     * @return Boolean
     * @throws IOException IOException
     */
    @Override
    @DistributedLock(
            name = "transform-task-import",
            keys = "T(com.github.sparkzxl.core.context.RequestLocalContextHolder).getTenantId()",
            expire = 360_000,
            acquireTimeout = 3_000,
            failureStrategy = ImportLockFailureStrategy.class
    )
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public Boolean importExcelCoverTask(MultipartFile multipartFile) throws IOException {
        return doImportExcelCoverTask(multipartFile);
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
     * Excel导出
     *
     * @param transformTaskDto 数据转换任务表导出DTO
     * @param response         http response
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @SneakyThrows(IOException.class)
    public void exportData(TransformTaskDTO transformTaskDto, HttpServletResponse response) {
        TransformTask transformTask = TransformTaskConvert.INSTANCE.convertTransformTask(transformTaskDto);
        List<TransformTask> transformTaskList = transformTaskRepository.list(new QueryWrapper<>(transformTask));
        List<TransformTaskExportVO> transformTaskExportVoList = Lists.newArrayList();
        if (CollectionUtils.isNotEmpty(transformTaskList)) {
            for (TransformTask task : transformTaskList) {
                TransformTaskExportVO taskExportVo = TransformTaskConvert.INSTANCE.convertTransformTaskExportVo(task);
                Long requestMappingId = task.getRequestMappingId();
                DataMapping requestDataMapping = dataMappingRepository.getById(requestMappingId);
                taskExportVo.setRequestDataMapping(toTaskDataMappingExportVo(requestDataMapping));
                List<FieldMapping> requestFieldMappingList = fieldMappingRepository.listByMappingId(requestMappingId);
                taskExportVo.setRequestFieldMappingList(toTaskFieldMappingExportVoList(requestFieldMappingList));
                Long responseMappingId = task.getResponseMappingId();
                DataMapping responseDataMapping = dataMappingRepository.getById(responseMappingId);
                taskExportVo.setResponseDataMapping(toTaskDataMappingExportVo(responseDataMapping));
                List<FieldMapping> responseFieldMappingList = fieldMappingRepository.listByMappingId(responseMappingId);
                taskExportVo.setResponseFieldMappingList(toTaskFieldMappingExportVoList(responseFieldMappingList));
                transformTaskExportVoList.add(taskExportVo);
            }
        }
        String json = JsonUtils.getJson().toJsonPretty(transformTaskExportVoList);
        InputStream inputStream = IoUtil.toUtf8Stream(json);
        ServletOutputStream outputStream = null;
        try {
            // 清空response
            response.reset();
            response.setContentType(ContentType.APPLICATION_OCTET_STREAM.getMimeType());
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            String filename = "transform_task_export_config_".concat(System.currentTimeMillis() + ".json");
            response.setHeader("Content-disposition", "attachment;filename=" + URLEncoder.encode(filename, StandardCharsets.UTF_8));
            outputStream = response.getOutputStream();
            int length;
            byte[] bs = new byte[1024];
            while ((length = inputStream.read(bs)) != -1) {
                outputStream.write(bs, 0, length);
            }
        } catch (IOException e) {
            log.error("导出任务数据JSON失败：{}", e.getMessage());
        } finally {
            if (Objects.nonNull(outputStream)) {
                outputStream.close();
            }
            if (Objects.nonNull(inputStream)) {
                inputStream.close();
            }
        }
    }

    @Override
    public boolean refreshCache(TransformTaskDTO transformTaskDto) {
        List<TransformTask> transformTaskList = transformTaskRepository.list();
        if (CollectionUtils.isEmpty(transformTaskList)) {
            return Boolean.TRUE;
        }
        Set<Long> fieldMappingIds = transformTaskList.stream()
                .flatMap(task -> Stream.of(task.getRequestMappingId(), task.getResponseMappingId()))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        fieldMappingIds.forEach(fieldMappingRepository::clearFieldMappingCache);
        Set<TransformTaskCacheKey> cacheKeys = transformTaskList.stream()
                .filter(task -> ObjectUtils.isNotEmpty(task.getSourceAppId()) && ObjectUtils.isNotEmpty(task.getSourceModelCode()))
                .map(task -> new TransformTaskCacheKey(task.getSourceAppId(), task.getSourceModelCode()))
                .collect(Collectors.toSet());
        for (TransformTaskCacheKey cacheKey : cacheKeys) {
            transformTaskRepository.clearTransformTaskListCache(cacheKey.appId(), cacheKey.modelCode());
            transformTaskRepository.listByAppIdAndModelCode(cacheKey.appId(), cacheKey.modelCode());
        }
        return Boolean.TRUE;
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

    private record ApiBindingPair(Api sourceApi, Api targetApi) {
    }

    private record ApiFieldKey(Long apiId, String fieldPath) {
    }

    private record ImportedTaskContext(TransformTaskExportVO exportVo,
                                       String taskLabel,
                                       TransformTask transformTask,
                                       Model sourceModel,
                                       Model targetModel,
                                       ApiBindingPair apiBindingPair) {
    }

    private record ImportedTransformTaskData(String tenantId,
                                             List<TransformTask> transformTaskList,
                                             List<DataMapping> dataMappingList,
                                             List<FieldMapping> fieldMappingList) {
    }

    private record TransformTaskCacheKey(String appId, String modelCode) {
    }
}
