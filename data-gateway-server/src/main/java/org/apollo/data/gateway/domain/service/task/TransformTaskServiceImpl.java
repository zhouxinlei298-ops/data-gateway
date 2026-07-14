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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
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
        transformTask.setTaskId(IdUtil.objectId());
        String sourceAppId = transformTaskSaveDto.getSourceAppId();
        Application sourceApplication = applicationRepository.getByAppId(sourceAppId);
        ArgumentAssert.notNull(sourceApplication, "源应用不存在");
        transformTask.setSourceAppType(sourceApplication.getAppType());
        transformTask.setSourceAppName(sourceApplication.getAppName());
        String targetAppId = transformTaskSaveDto.getTargetAppId();
        Application targetApplication = applicationRepository.getByAppId(targetAppId);
        ArgumentAssert.notNull(targetApplication, "目标应用不存在");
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
        Boolean requestTransform = transformTask.getRequestTransform();
        if (requestTransform) {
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
            for (TaskFieldMappingDTO taskFieldMappingDto : requestFieldMappingList) {
                FieldMapping fieldMapping = new FieldMapping();
                fieldMapping.setMappingId(requestMappingId);
                fillFieldMappingConfig(fieldMapping, taskFieldMappingDto);
                fieldMappingList.add(fieldMapping);
            }
        }
        Boolean responseTransform = transformTask.getResponseTransform();
        if (responseTransform) {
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
            transformTaskRepository.clearTransformTaskListCache(transformTask.getSourceAppId(), transformTask.getSourceModelCode());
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
        updateCheck(transformTaskUpdateDto);
        TransformTask transformTask = convertUpdateTransformTaskModel(transformTaskUpdateDto);
        Long transformTaskId = transformTaskUpdateDto.getId();
        TransformTask originalTransformTask = transformTaskRepository.getById(transformTaskId);
        ArgumentAssert.notNull(originalTransformTask, "数据转换任务不存在");
        clearFieldMappingData(originalTransformTask);
        String sourceAppId = transformTaskUpdateDto.getSourceAppId();
        Application sourceApplication = applicationRepository.getByAppId(sourceAppId);
        ArgumentAssert.notNull(sourceApplication, "源应用不存在");
        transformTask.setSourceAppType(sourceApplication.getAppType());
        transformTask.setSourceAppName(sourceApplication.getAppName());
        String targetAppId = transformTaskUpdateDto.getTargetAppId();
        Application targetApplication = applicationRepository.getByAppId(targetAppId);
        ArgumentAssert.notNull(targetApplication, "目标应用不存在");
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
        Boolean requestTransform = transformTask.getRequestTransform();
        if (requestTransform) {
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
        Boolean responseTransform = transformTask.getResponseTransform();
        if (responseTransform) {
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
            transformTaskRepository.clearTransformTaskListCache(originalTransformTask.getSourceAppId(), originalTransformTask.getSourceModelCode());
            transformTaskRepository.clearTransformTaskListCache(transformTask.getSourceAppId(), transformTask.getSourceModelCode());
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
        Set<String> uniqueKeys = new java.util.HashSet<>();
        for (int index = 0; index < fieldMappingList.size(); index++) {
            TaskFieldMappingDTO fieldMapping = fieldMappingList.get(index);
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
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(TransformTaskUpdateDTO transformTaskUpdateDto) {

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
        return TransformTaskConvert.INSTANCE.convertTransformTask(transformTaskUpdateDto);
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
            // 清除转换任务缓存
            transformTaskRepository.clearTransformTaskListCache(transformTask.getSourceAppId(), transformTask.getSourceModelCode());
            return transformTaskRepository.removeById(id);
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
            fieldMappingRepository.clearFieldMappingCache(originalRequestMappingId);
        }
        Long originalResponseMappingId = transformTask.getResponseMappingId();
        if (ObjectUtils.isNotEmpty(originalResponseMappingId)) {
            dataMappingRepository.removeById(originalResponseMappingId);
            fieldMappingRepository.remove(new LambdaQueryWrapper<FieldMapping>()
                    .eq(FieldMapping::getMappingId, originalResponseMappingId));
            fieldMappingRepository.clearFieldMappingCache(originalResponseMappingId);
        }
    }

    /**
     * 重建导入的请求字段映射，按目标环境中的 API 与字段路径重新定位字段 ID。
     */
    private void prepareImportedRequestFieldMapping(FieldMapping fieldMapping,
                                                    Long mappingId,
                                                    String tenantId,
                                                    Api sourceApi,
                                                    Api targetApi) {
        resetImportedFieldMapping(fieldMapping, mappingId, tenantId);
        fieldMapping.setSourceFieldId(resolveRequestFieldId(sourceApi, fieldMapping.getSourceField(), "源API请求字段定义不存在"));
        fieldMapping.setTargetFieldId(resolveRequestFieldId(targetApi, fieldMapping.getTargetField(), "目标API请求字段定义不存在"));
    }

    /**
     * 重建导入的响应字段映射，响应映射字段来自响应字段定义表。
     */
    private void prepareImportedResponseFieldMapping(FieldMapping fieldMapping,
                                                     Long mappingId,
                                                     String tenantId,
                                                     Api sourceApi,
                                                     Api targetApi) {
        resetImportedFieldMapping(fieldMapping, mappingId, tenantId);
        fieldMapping.setSourceFieldId(resolveResponseFieldId(sourceApi, fieldMapping.getSourceField(), "源API响应字段定义不存在"));
        fieldMapping.setTargetFieldId(resolveResponseFieldId(targetApi, fieldMapping.getTargetField(), "目标API响应字段定义不存在"));
    }

    private void resetImportedFieldMapping(FieldMapping fieldMapping, Long mappingId, String tenantId) {
        fieldMapping.setId(null);
        fieldMapping.setMappingId(mappingId);
        fieldMapping.setTenantId(tenantId);
        fieldMapping.setCreatedBy("admin");
        fieldMapping.setCreatedAt(null);
        fieldMapping.setUpdatedBy("admin");
        fieldMapping.setUpdatedAt(null);
    }

    private Long resolveRequestFieldId(Api api, ApiRequestField exportedField, String errorMessage) {
        ArgumentAssert.notNull(api, "API接口不存在");
        ArgumentAssert.notNull(exportedField, errorMessage);
        ApiRequestField field = apiRequestFieldRepository.getOne(new LambdaQueryWrapper<ApiRequestField>()
                .eq(ApiRequestField::getApiId, api.getId())
                .eq(ApiRequestField::getFieldPath, exportedField.getFieldPath()));
        ArgumentAssert.notNull(field, errorMessage);
        return field.getId();
    }

    private Long resolveResponseFieldId(Api api, ApiRequestField exportedField, String errorMessage) {
        ArgumentAssert.notNull(api, "API接口不存在");
        ArgumentAssert.notNull(exportedField, errorMessage);
        ApiResponseField field = apiResponseFieldRepository.getOne(new LambdaQueryWrapper<ApiResponseField>()
                .eq(ApiResponseField::getApiId, api.getId())
                .eq(ApiResponseField::getFieldPath, exportedField.getFieldPath()));
        ArgumentAssert.notNull(field, errorMessage);
        return field.getId();
    }

    private ImportedTransformTaskData buildImportedTransformTaskData(MultipartFile multipartFile) throws IOException {
        String originalFilename = multipartFile.getOriginalFilename();
        String extension = FileNameUtils.getExtension(originalFilename);
        ArgumentAssert.isTrue("json".equals(extension), "不是json文件,校验失败");
        String apiJson = IoUtil.read(multipartFile.getInputStream(), StandardCharsets.UTF_8);
        List<TransformTaskExportVO> transformTaskExportVoList = JSONArray.parseArray(apiJson, TransformTaskExportVO.class);
        List<TransformTask> finalTransformTaskList = Lists.newArrayList();
        List<DataMapping> finalDataMappingList = Lists.newArrayList();
        List<FieldMapping> finalFieldMappingList = Lists.newArrayList();
        String tenantId = RequestLocalContextHolder.getTenantId();
        List<String> appTypeList = Stream.concat(
                        transformTaskExportVoList.stream().map(TransformTaskExportVO::getSourceAppType),
                        transformTaskExportVoList.stream().map(TransformTaskExportVO::getTargetAppType)
                ).distinct()
                .collect(Collectors.toList());
        List<Application> applicationList = applicationRepository.listByAppTypeList(appTypeList);
        Map<String, Application> applicationMap = applicationList.stream().collect(Collectors.toMap(Application::getAppType, Function.identity(), (k1, k2) -> k2));
        for (TransformTaskExportVO taskExportVo : transformTaskExportVoList) {
            long apiId = IdUtil.getSnowflakeNextId();
            TransformTask transformTask = new TransformTask();
            transformTask.setId(apiId);
            String sourceAppType = taskExportVo.getSourceAppType();
            Application sourceApplication = applicationMap.get(sourceAppType);
            ArgumentAssert.notNull(sourceApplication, "源应用不存在");
            transformTask.setTenantId(tenantId);
            transformTask.setTaskId(IdUtil.objectId());
            transformTask.setTaskName(taskExportVo.getTaskName());
            transformTask.setSourceAppId(sourceApplication.getAppId());
            transformTask.setSourceAppType(sourceApplication.getAppType());
            transformTask.setSourceAppName(sourceApplication.getAppName());
            transformTask.setSourceModelCode(taskExportVo.getSourceModelCode());
            transformTask.setSourceModelName(taskExportVo.getSourceModelName());
            String targetAppType = taskExportVo.getTargetAppType();
            Application targetApplication = applicationMap.get(targetAppType);
            ArgumentAssert.notNull(targetApplication, "目标应用不存在");
            transformTask.setTargetAppId(targetApplication.getAppId());
            transformTask.setTargetAppType(targetApplication.getAppType());
            transformTask.setTargetAppName(targetApplication.getAppName());
            transformTask.setTargetModelCode(taskExportVo.getTargetModelCode());
            transformTask.setTargetModelName(taskExportVo.getTargetModelName());
            ApiBindingPair apiBindingPair = resolveTaskApis(
                    sourceApplication.getAppId(),
                    taskExportVo.getSourceModelCode(),
                    targetApplication.getAppId(),
                    taskExportVo.getTargetModelCode());
            transformTask.setSourceApiId(apiBindingPair.sourceApi().getId());
            transformTask.setTargetApiId(apiBindingPair.targetApi().getId());
            transformTask.setTargetParamRuleSchema(taskExportVo.getTargetParamRuleSchema());
            ArgumentAssert.notEmpty(transformTask.getTargetParamRuleSchema(), "目标入参规则不能为空");
            transformTask.setRequestTransform(taskExportVo.getRequestTransform());
            transformTask.setRequestShouldReEncrypt(taskExportVo.getRequestShouldReEncrypt());
            transformTask.setResponseShouldReEncrypt(taskExportVo.getResponseShouldReEncrypt());
            transformTask.setResponseTransform(taskExportVo.getResponseTransform());
            DataMapping requestDataMapping = toImportedDataMapping(taskExportVo.getRequestDataMapping(), IdUtil.getSnowflakeNextId(), tenantId);
            long requestDataMappingId = IdUtil.getSnowflakeNextId();
            if (ObjectUtils.isNotEmpty(requestDataMapping)) {
                requestDataMappingId = requestDataMapping.getId();
                List<TaskFieldMappingExportVO> requestFieldMappingList = taskExportVo.getRequestFieldMappingList();
                if (CollectionUtils.isNotEmpty(requestFieldMappingList)) {
                    for (TaskFieldMappingExportVO fieldMappingExportVo : requestFieldMappingList) {
                        FieldMapping fieldMapping = toImportedFieldMapping(fieldMappingExportVo);
                        prepareImportedRequestFieldMapping(fieldMapping, requestDataMappingId, tenantId, apiBindingPair.sourceApi(), apiBindingPair.targetApi());
                        finalFieldMappingList.add(fieldMapping);
                    }
                }
                transformTask.setRequestMappingId(requestDataMappingId);
                finalDataMappingList.add(requestDataMapping);
            }

            DataMapping responseDataMapping = toImportedDataMapping(taskExportVo.getResponseDataMapping(), IdUtil.getSnowflakeNextId(), tenantId);
            long responseDataMappingId = IdUtil.getSnowflakeNextId();
            if (ObjectUtils.isNotEmpty(responseDataMapping)) {
                responseDataMappingId = responseDataMapping.getId();
                List<TaskFieldMappingExportVO> responseFieldMappingList = taskExportVo.getResponseFieldMappingList();
                if (CollectionUtils.isNotEmpty(responseFieldMappingList)) {
                    for (TaskFieldMappingExportVO fieldMappingExportVo : responseFieldMappingList) {
                        FieldMapping fieldMapping = toImportedFieldMapping(fieldMappingExportVo);
                        prepareImportedResponseFieldMapping(fieldMapping, responseDataMappingId, tenantId, apiBindingPair.sourceApi(), apiBindingPair.targetApi());
                        finalFieldMappingList.add(fieldMapping);
                    }
                }
                transformTask.setResponseMappingId(responseDataMappingId);
                finalDataMappingList.add(responseDataMapping);
            }
            finalTransformTaskList.add(transformTask);
        }
        return new ImportedTransformTaskData(tenantId, finalTransformTaskList, finalDataMappingList, finalFieldMappingList);
    }

    private DataMapping toImportedDataMapping(TaskDataMappingExportVO exportVo, Long mappingId, String tenantId) {
        if (ObjectUtils.isEmpty(exportVo)) {
            return null;
        }
        DataMapping dataMapping = new DataMapping();
        dataMapping.setId(mappingId);
        dataMapping.setTenantId(tenantId);
        dataMapping.setModelCode(exportVo.getModelCode());
        dataMapping.setMappingName(exportVo.getMappingName());
        dataMapping.setMappingType(exportVo.getMappingType());
        dataMapping.setStatus(exportVo.getStatus());
        dataMapping.setCreatedBy("admin");
        dataMapping.setUpdatedBy("admin");
        return dataMapping;
    }

    private FieldMapping toImportedFieldMapping(TaskFieldMappingExportVO exportVo) {
        FieldMapping fieldMapping = new FieldMapping();
        fieldMapping.setSourceField(new ApiRequestField().setFieldPath(exportVo.getSourceFieldPath()));
        fieldMapping.setTargetField(new ApiRequestField().setFieldPath(exportVo.getTargetFieldPath()));
        fieldMapping.setMappingMode(exportVo.getMappingMode());
        fieldMapping.setStaticValue(exportVo.getStaticValue());
        fieldMapping.setValueMappingId(exportVo.getValueMappingId());
        fieldMapping.setDefaultRuleId(exportVo.getDefaultRuleId());
        fieldMapping.setConditionRuleId(exportVo.getConditionRuleId());
        fieldMapping.setComposeRuleId(exportVo.getComposeRuleId());
        fieldMapping.setTypeConversionRuleId(exportVo.getTypeConversionRuleId());
        fieldMapping.setTransformExpr(exportVo.getTransformExpr());
        return fieldMapping;
    }

    private void saveImportedTransformTaskData(ImportedTransformTaskData importedData) {
        if (CollectionUtils.isNotEmpty(importedData.transformTaskList())) {
            transformTaskRepository.saveBatch(importedData.transformTaskList());
        }
        if (CollectionUtils.isNotEmpty(importedData.dataMappingList())) {
            dataMappingRepository.saveBatch(importedData.dataMappingList());
        }
        if (CollectionUtils.isNotEmpty(importedData.fieldMappingList())) {
            fieldMappingRepository.saveBatch(importedData.fieldMappingList());
        }
    }

    private void clearImportedTaskMatches(List<TransformTask> transformTaskList) {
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
            for (TransformTask matchedTask : matchedTaskList) {
                clearFieldMappingData(matchedTask);
                transformTaskRepository.clearTransformTaskListCache(matchedTask.getSourceAppId(), matchedTask.getSourceModelCode());
                transformTaskRepository.removeById(matchedTask.getId());
            }
        }
    }

    private void clearImportedTaskCaches(List<TransformTask> transformTaskList) {
        for (TransformTask transformTask : transformTaskList) {
            transformTaskRepository.clearTransformTaskListCache(transformTask.getSourceAppId(), transformTask.getSourceModelCode());
        }
    }

    /**
     * Excel导入
     *
     * @param multipartFile: 文件
     * @return Integer
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public Boolean importExcel(MultipartFile multipartFile, String importMode) throws IOException {
        if (ObjectUtils.isNotEmpty(importMode)) {
            ArgumentAssert.isTrue(IMPORT_MODE_FULL_COVER.equals(importMode) || IMPORT_MODE_UPDATE_COVER.equals(importMode), "导入方式不正确");
        }
        if (IMPORT_MODE_UPDATE_COVER.equals(importMode)) {
            return importExcelCoverTask(multipartFile);
        }
        ImportedTransformTaskData importedData = buildImportedTransformTaskData(multipartFile);
        transformTaskRepository.deleteByTenantId(importedData.tenantId());
        dataMappingRepository.deleteByTenantId(importedData.tenantId());
        fieldMappingRepository.deleteByTenantId(importedData.tenantId());
        saveImportedTransformTaskData(importedData);
        return Boolean.TRUE;
    }

    /**
     * Excel导入，覆盖更新导入文件中的任务。
     *
     * @param multipartFile 文件
     * @return Boolean
     * @throws IOException IOException
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public Boolean importExcelCoverTask(MultipartFile multipartFile) throws IOException {
        ImportedTransformTaskData importedData = buildImportedTransformTaskData(multipartFile);
        clearImportedTaskMatches(importedData.transformTaskList());
        saveImportedTransformTaskData(importedData);
        clearImportedTaskCaches(importedData.transformTaskList());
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

    private record ImportedTransformTaskData(String tenantId,
                                             List<TransformTask> transformTaskList,
                                             List<DataMapping> dataMappingList,
                                             List<FieldMapping> fieldMappingList) {
    }

    private record TransformTaskCacheKey(String appId, String modelCode) {
    }
}
