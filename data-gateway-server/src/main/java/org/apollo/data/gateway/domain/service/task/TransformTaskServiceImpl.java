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
import org.apollo.data.gateway.domain.model.vo.task.TaskFieldMappingVO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskExportVO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskVO;
import org.apollo.data.gateway.domain.repository.api.ApiModelRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRequestFieldRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.mapping.DataMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.MappingRuleRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.api.ApiModelInfo;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.entity.mapping.DataMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.enums.MappingTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.mapping.ComposeRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.DefaultValueRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingConditionRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingModeEnum;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleConfig;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleConfigParser;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionRule;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.json.JsonUtils;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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

    private static final String SOURCE_FIELD_PATH_PLACEHOLDER = "${sourceFieldPath}";
    private static final String SOURCE_FIELD_PATHS_PLACEHOLDER = "${sourceFieldPaths}";
    private static final String SEPARATOR_PLACEHOLDER = "${separator}";
    private static final String RIGHT_VALUE_PLACEHOLDER = "${rightValue}";
    private static final String TEMPLATE_PLACEHOLDER = "${template}";
    private static final String VALUE_PLACEHOLDER = "${value}";
    private static final String KEY_PLACEHOLDER = "${key}";
    private static final String EXPRESSION_PLACEHOLDER = "${expression}";
    private static final String SOURCE_PATTERN_PLACEHOLDER = "${sourcePattern}";
    private static final String TARGET_PATTERN_PLACEHOLDER = "${targetPattern}";
    private static final String SCALE_PLACEHOLDER = "${scale}";
    private static final String ROUNDING_MODE_PLACEHOLDER = "${roundingMode}";
    private static final String TRUE_VALUES_PLACEHOLDER = "${trueValues}";
    private static final String FALSE_VALUES_PLACEHOLDER = "${falseValues}";
    private static final String NUMBER_TYPE_PLACEHOLDER = "${numberType}";

    private final TransformTaskRepository transformTaskRepository;
    private final DataMappingRepository dataMappingRepository;
    private final FieldMappingRepository fieldMappingRepository;
    private final ApiRequestFieldRepository apiRequestFieldRepository;
    private final ApiRepository apiRepository;
    private final ApplicationRepository applicationRepository;
    private final ApiModelRepository apiModelRepository;
    private final MappingRuleRepository mappingRuleRepository;

    private final MappingRuleConfigParser mappingRuleConfigParser = new MappingRuleConfigParser();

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
            taskFieldMappingVo.setDefaultRuleId(fieldMapping.getDefaultRuleId());
            taskFieldMappingVo.setConditionRuleId(fieldMapping.getConditionRuleId());
            taskFieldMappingVo.setComposeRuleId(fieldMapping.getComposeRuleId());
            taskFieldMappingVo.setTypeConversionRuleId(fieldMapping.getTypeConversionRuleId());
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
        String modelCode = transformTaskSaveDto.getModelCode();
        Long sourceApiCount = apiRepository.countApiByModelCode(sourceAppId, modelCode);
        ArgumentAssert.isFalse(sourceApiCount == 0, "源API接口不存在");
        Long targetApiCount = apiRepository.countApiByModelCode(targetAppId, modelCode);
        ArgumentAssert.isFalse(targetApiCount == 0, "目标API接口不存在");
        ApiModelInfo apiModelInfo = apiModelRepository.getByCode(sourceApplication.getAppType(), modelCode);
        transformTask.setSourceModelCode(apiModelInfo.getCode());
        transformTask.setSourceModelName(apiModelInfo.getName());
        transformTask.setTargetModelCode(apiModelInfo.getCode());
        transformTask.setTargetModelName(apiModelInfo.getName());

        List<DataMapping> dataMappingList = Lists.newArrayList();
        List<FieldMapping> fieldMappingList = Lists.newArrayList();
        Boolean requestTransform = transformTask.getRequestTransform();
        if (requestTransform) {
            long requestMappingId = IdUtil.getSnowflakeNextId();
            DataMapping dataMapping = new DataMapping();
            dataMapping.setId(requestMappingId);
            dataMapping.setModelCode(apiModelInfo.getCode());
            dataMapping.setMappingName(apiModelInfo.getName() + "-请求字段映射");
            dataMapping.setMappingType(MappingTypeEnum.REQUEST.getCode());
            dataMappingList.add(dataMapping);
            transformTask.setRequestMappingId(requestMappingId);
            List<TaskFieldMappingDTO> requestFieldMappingList = transformTaskSaveDto.getRequestFieldMappingList();
            ArgumentAssert.notEmpty(requestFieldMappingList, "请求字段映射列表不能为空");
            for (TaskFieldMappingDTO taskFieldMappingDto : requestFieldMappingList) {
                FieldMapping fieldMapping = new FieldMapping();
                fieldMapping.setMappingId(requestMappingId);
                fieldMapping.setSourceFieldId(taskFieldMappingDto.getSourceFieldId());
                fieldMapping.setTargetFieldId(taskFieldMappingDto.getTargetFieldId());
                fillFieldMappingConfig(fieldMapping, taskFieldMappingDto);
                fieldMappingList.add(fieldMapping);
            }
        }
        Boolean responseTransform = transformTask.getResponseTransform();
        if (responseTransform) {
            long requestMappingId = IdUtil.getSnowflakeNextId();
            DataMapping dataMapping = new DataMapping();
            dataMapping.setId(requestMappingId);
            dataMapping.setModelCode(apiModelInfo.getCode());
            dataMapping.setMappingName(apiModelInfo.getName() + "-响应字段映射");
            dataMapping.setMappingType(MappingTypeEnum.RESPONSE.getCode());
            dataMappingList.add(dataMapping);
            transformTask.setResponseMappingId(dataMapping.getId());
            List<TaskFieldMappingDTO> responseFieldMappingList = transformTaskSaveDto.getResponseFieldMappingList();
            ArgumentAssert.notEmpty(responseFieldMappingList, "响应字段映射列表不能为空");
            for (TaskFieldMappingDTO taskFieldMappingDto : responseFieldMappingList) {
                FieldMapping fieldMapping = new FieldMapping();
                fieldMapping.setMappingId(requestMappingId);
                fieldMapping.setSourceFieldId(taskFieldMappingDto.getSourceFieldId());
                fieldMapping.setTargetFieldId(taskFieldMappingDto.getTargetFieldId());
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
        return transformTaskRepository.save(transformTask);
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
        String modelCode = transformTaskUpdateDto.getModelCode();
        Long sourceApiCount = apiRepository.countApiByModelCode(sourceAppId, modelCode);
        ArgumentAssert.isFalse(sourceApiCount == 0, "源API接口不存在");
        Long targetApiCount = apiRepository.countApiByModelCode(targetAppId, modelCode);
        ArgumentAssert.isFalse(targetApiCount == 0, "目标API接口不存在");
        ApiModelInfo apiModelInfo = apiModelRepository.getByCode(sourceApplication.getAppType(), modelCode);
        transformTask.setSourceModelCode(apiModelInfo.getCode());
        transformTask.setSourceModelName(apiModelInfo.getName());
        transformTask.setTargetModelCode(apiModelInfo.getCode());
        transformTask.setTargetModelName(apiModelInfo.getName());

        List<DataMapping> dataMappingList = Lists.newArrayList();
        List<FieldMapping> fieldMappingList = Lists.newArrayList();
        Boolean requestTransform = transformTask.getRequestTransform();
        if (requestTransform) {
            long requestMappingId = IdUtil.getSnowflakeNextId();
            DataMapping dataMapping = new DataMapping();
            dataMapping.setId(requestMappingId);
            dataMapping.setModelCode(apiModelInfo.getCode());
            dataMapping.setMappingName(apiModelInfo.getName() + "-请求字段映射");
            dataMapping.setMappingType(MappingTypeEnum.REQUEST.getCode());
            dataMappingList.add(dataMapping);
            transformTask.setRequestMappingId(requestMappingId);
            List<TaskFieldMappingDTO> requestFieldMappingList = transformTaskUpdateDto.getRequestFieldMappingList();
            ArgumentAssert.notEmpty(requestFieldMappingList, "请求字段映射列表不能为空");
            for (TaskFieldMappingDTO taskFieldMappingDto : requestFieldMappingList) {
                FieldMapping fieldMapping = new FieldMapping();
                fieldMapping.setMappingId(requestMappingId);
                fieldMapping.setSourceFieldId(taskFieldMappingDto.getSourceFieldId());
                fieldMapping.setTargetFieldId(taskFieldMappingDto.getTargetFieldId());
                fillFieldMappingConfig(fieldMapping, taskFieldMappingDto);
                fieldMappingList.add(fieldMapping);
            }
        }
        Boolean responseTransform = transformTask.getResponseTransform();
        if (responseTransform) {
            long requestMappingId = IdUtil.getSnowflakeNextId();
            DataMapping dataMapping = new DataMapping();
            dataMapping.setId(requestMappingId);
            dataMapping.setModelCode(apiModelInfo.getCode());
            dataMapping.setMappingName(apiModelInfo.getName() + "-响应字段映射");
            dataMapping.setMappingType(MappingTypeEnum.RESPONSE.getCode());
            dataMappingList.add(dataMapping);
            transformTask.setResponseMappingId(dataMapping.getId());
            List<TaskFieldMappingDTO> responseFieldMappingList = transformTaskUpdateDto.getResponseFieldMappingList();
            ArgumentAssert.notEmpty(responseFieldMappingList, "响应字段映射列表不能为空");
            for (TaskFieldMappingDTO taskFieldMappingDto : responseFieldMappingList) {
                FieldMapping fieldMapping = new FieldMapping();
                fieldMapping.setMappingId(requestMappingId);
                fieldMapping.setSourceFieldId(taskFieldMappingDto.getSourceFieldId());
                fieldMapping.setTargetFieldId(taskFieldMappingDto.getTargetFieldId());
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
        LambdaUpdateWrapper<TransformTask> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(transformTask, lambdaUpdateWrapper);
        // 清除原始缓存
        transformTaskRepository.clearTransformTaskListCache(originalTransformTask.getSourceAppId(), originalTransformTask.getSourceModelCode());
        return transformTaskRepository.update(transformTask, lambdaUpdateWrapper);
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
        Long defaultRuleId = supportsDefaultRule(mappingMode) ? taskFieldMappingDto.getDefaultRuleId() : null;
        Long conditionRuleId = supportsAdvancedRule(mappingMode) ? taskFieldMappingDto.getConditionRuleId() : null;
        Long composeRuleId = supportsAdvancedRule(mappingMode) ? taskFieldMappingDto.getComposeRuleId() : null;
        Long typeConversionRuleId = supportsTypeConversionRule(mappingMode) ? taskFieldMappingDto.getTypeConversionRuleId() : null;
        fieldMapping.setMappingMode(mappingMode.getCode());
        if (mappingMode == MappingModeEnum.STATIC_VALUE) {
            ArgumentAssert.notEmpty(taskFieldMappingDto.getStaticValue(), "固定值不能为空");
            fieldMapping.setStaticValue(taskFieldMappingDto.getStaticValue());
        } else {
            fieldMapping.setStaticValue(null);
        }
        if (mappingMode == MappingModeEnum.VALUE_MAPPING) {
            ArgumentAssert.notNull(taskFieldMappingDto.getValueMappingId(), "值映射规则ID不能为空");
            fieldMapping.setValueMappingId(taskFieldMappingDto.getValueMappingId());
        } else {
            fieldMapping.setValueMappingId(null);
        }
        fieldMapping.setDefaultRuleId(defaultRuleId);
        fieldMapping.setConditionRuleId(conditionRuleId);
        fieldMapping.setComposeRuleId(composeRuleId);
        fieldMapping.setTypeConversionRuleId(typeConversionRuleId);
        fieldMapping.setTransformExpr(buildMappingRuleSnapshot(
                taskFieldMappingDto,
                mappingMode,
                defaultRuleId,
                conditionRuleId,
                composeRuleId,
                typeConversionRuleId));
    }

    private boolean supportsDefaultRule(MappingModeEnum mappingMode) {
        return mappingMode == MappingModeEnum.SOURCE_VALUE || mappingMode == MappingModeEnum.ADVANCED;
    }

    private boolean supportsAdvancedRule(MappingModeEnum mappingMode) {
        return mappingMode == MappingModeEnum.ADVANCED;
    }

    private boolean supportsTypeConversionRule(MappingModeEnum mappingMode) {
        return mappingMode != MappingModeEnum.VALUE_MAPPING;
    }

    private String buildMappingRuleSnapshot(TaskFieldMappingDTO taskFieldMappingDto,
                                            MappingModeEnum mappingMode,
                                            Long defaultRuleId,
                                            Long conditionRuleId,
                                            Long composeRuleId,
                                            Long typeConversionRuleId) {
        MappingRuleConfig ruleConfig = mappingRuleConfigParser.parse(taskFieldMappingDto.getTransformExpr());
        if (defaultRuleId == null) {
            ruleConfig.setDefaultValueRule(null);
        }
        if (conditionRuleId == null) {
            ruleConfig.setConditionRule(null);
        }
        if (composeRuleId == null) {
            ruleConfig.setComposeRule(null);
        }
        if (typeConversionRuleId == null) {
            ruleConfig.setTypeConversionRule(null);
        }
        boolean ruleSnapshotApplied = false;
        if (defaultRuleId != null) {
            MappingRule defaultRule = getMappingRule(defaultRuleId);
            ruleConfig.setDefaultValueRule(mergeDefaultValueRule(
                    ruleConfig.getDefaultValueRule(),
                    parseDefaultRule(defaultRule)));
            validateRuleTemplateParams(defaultRule, ruleConfig);
            ruleSnapshotApplied = true;
        }
        if (conditionRuleId != null) {
            MappingRule conditionRule = getMappingRule(conditionRuleId);
            ruleConfig.setConditionRule(mergeConditionRule(
                    ruleConfig.getConditionRule(),
                    parseConditionRule(conditionRule),
                    taskFieldMappingDto.getSourceFieldId()));
            validateRuleTemplateParams(conditionRule, ruleConfig);
            ruleSnapshotApplied = true;
        }
        if (composeRuleId != null) {
            MappingRule composeRule = getMappingRule(composeRuleId);
            ruleConfig.setComposeRule(mergeComposeRule(
                    ruleConfig.getComposeRule(),
                    parseComposeRule(composeRule),
                    taskFieldMappingDto.getSourceFieldId()));
            validateRuleTemplateParams(composeRule, ruleConfig);
            ruleSnapshotApplied = true;
        }
        if (typeConversionRuleId != null) {
            MappingRule typeConversionRule = getMappingRule(typeConversionRuleId);
            ruleConfig.setTypeConversionRule(mergeTypeConversionRule(
                    ruleConfig.getTypeConversionRule(),
                    parseTypeConversionRule(typeConversionRule),
                    typeConversionRule));
            validateRuleTemplateParams(typeConversionRule, ruleConfig);
            ruleSnapshotApplied = true;
        }
        if (!ruleSnapshotApplied && !hasSanitizedRuleConfig(mappingMode, taskFieldMappingDto)) {
            return taskFieldMappingDto.getTransformExpr();
        }
        return writeRuleConfig(ruleConfig);
    }

    private boolean hasSanitizedRuleConfig(MappingModeEnum mappingMode, TaskFieldMappingDTO taskFieldMappingDto) {
        return !supportsDefaultRule(mappingMode) && taskFieldMappingDto.getDefaultRuleId() != null
                || !supportsAdvancedRule(mappingMode) && taskFieldMappingDto.getConditionRuleId() != null
                || !supportsAdvancedRule(mappingMode) && taskFieldMappingDto.getComposeRuleId() != null
                || !supportsTypeConversionRule(mappingMode) && taskFieldMappingDto.getTypeConversionRuleId() != null
                || taskFieldMappingDto.getTypeConversionRuleId() == null && hasText(taskFieldMappingDto.getTransformExpr());
    }

    private DefaultValueRule parseDefaultRule(MappingRule rule) {
        return mappingRuleConfigParser.parseDefaultValueRule(rule);
    }

    private MappingConditionRule parseConditionRule(MappingRule rule) {
        return mappingRuleConfigParser.parseConditionRule(rule);
    }

    private ComposeRule parseComposeRule(MappingRule rule) {
        return mappingRuleConfigParser.parseComposeRule(rule);
    }

    private TypeConversionRule parseTypeConversionRule(MappingRule rule) {
        return mappingRuleConfigParser.parseTypeConversionRule(rule);
    }

    private MappingRule getMappingRule(Long ruleId) {
        MappingRule mappingRule = mappingRuleRepository.getById(ruleId);
        ArgumentAssert.notNull(mappingRule, "映射通用规则不存在");
        return mappingRule;
    }

    private void validateRuleTemplateParams(MappingRule mappingRule, MappingRuleConfig ruleConfig) {
        String templateParams = mappingRule.getTemplateParams();
        if (templateParams == null || templateParams.isBlank()) {
            return;
        }
        JsonNode paramsNode;
        try {
            paramsNode = DataMappingRequestResolver.OBJECT_MAPPER.readTree(templateParams);
        } catch (Exception ex) {
            throw new IllegalArgumentException("模板参数配置不是合法JSON", ex);
        }
        if (!paramsNode.isArray()) {
            return;
        }
        for (JsonNode paramNode : paramsNode) {
            if (!paramNode.path("required").asBoolean(false)) {
                continue;
            }
            String name = paramNode.path("name").asText(null);
            if (name != null && !isTemplateParamResolved(name, ruleConfig)) {
                throw new IllegalArgumentException("映射规则模板参数未配置：" + name);
            }
        }
    }

    private boolean isTemplateParamResolved(String name, MappingRuleConfig ruleConfig) {
        return switch (name) {
            case "sourceFieldPath", "leftPath" -> ruleConfig.getConditionRule() != null
                    && hasText(ruleConfig.getConditionRule().getLeftPath())
                    && !SOURCE_FIELD_PATH_PLACEHOLDER.equals(ruleConfig.getConditionRule().getLeftPath());
            case "rightValue" -> ruleConfig.getConditionRule() != null
                    && hasText(ruleConfig.getConditionRule().getRightValue());
            case "sourceFieldPaths" -> ruleConfig.getComposeRule() != null
                    && CollectionUtils.isNotEmpty(ruleConfig.getComposeRule().getSourceFieldPaths())
                    && ruleConfig.getComposeRule().getSourceFieldPaths().stream()
                    .allMatch(value -> hasText(value) && !SOURCE_FIELD_PATHS_PLACEHOLDER.equals(value));
            case "separator" -> ruleConfig.getComposeRule() != null
                    && ruleConfig.getComposeRule().getSeparator() != null;
            case "template" -> ruleConfig.getComposeRule() != null
                    && hasText(ruleConfig.getComposeRule().getTemplate());
            case "value" -> ruleConfig.getDefaultValueRule() != null
                    && ruleConfig.getDefaultValueRule().getValue() != null;
            case "key" -> ruleConfig.getDefaultValueRule() != null
                    && hasText(ruleConfig.getDefaultValueRule().getKey());
            case "expression" -> ruleConfig.getDefaultValueRule() != null
                    && hasText(ruleConfig.getDefaultValueRule().getExpression());
            case "sourcePattern" -> ruleConfig.getTypeConversionRule() != null
                    && hasText(ruleConfig.getTypeConversionRule().getSourcePattern());
            case "targetPattern" -> ruleConfig.getTypeConversionRule() != null
                    && hasText(ruleConfig.getTypeConversionRule().getTargetPattern());
            case "scale" -> ruleConfig.getTypeConversionRule() != null
                    && ruleConfig.getTypeConversionRule().getScale() != null;
            case "roundingMode" -> ruleConfig.getTypeConversionRule() != null
                    && hasText(ruleConfig.getTypeConversionRule().getRoundingMode());
            case "trueValues" -> ruleConfig.getTypeConversionRule() != null
                    && CollectionUtils.isNotEmpty(ruleConfig.getTypeConversionRule().getTrueValues());
            case "falseValues" -> ruleConfig.getTypeConversionRule() != null
                    && CollectionUtils.isNotEmpty(ruleConfig.getTypeConversionRule().getFalseValues());
            case "numberType" -> ruleConfig.getTypeConversionRule() != null
                    && hasText(ruleConfig.getTypeConversionRule().getNumberType());
            default -> true;
        };
    }

    private DefaultValueRule mergeDefaultValueRule(DefaultValueRule bindingRule, DefaultValueRule templateRule) {
        if (templateRule == null) {
            return bindingRule;
        }
        return DefaultValueRule.builder()
                .type(templateRule.getType())
                .value(resolveStringTemplate(
                        templateRule.getValue(),
                        bindingRule == null ? null : bindingRule.getValue(),
                        VALUE_PLACEHOLDER))
                .key(resolveStringTemplate(
                        templateRule.getKey(),
                        bindingRule == null ? null : bindingRule.getKey(),
                        KEY_PLACEHOLDER))
                .expression(resolveStringTemplate(
                        templateRule.getExpression(),
                        bindingRule == null ? null : bindingRule.getExpression(),
                        EXPRESSION_PLACEHOLDER))
                .build();
    }

    private MappingConditionRule mergeConditionRule(MappingConditionRule bindingRule,
                                                    MappingConditionRule templateRule,
                                                    Long sourceFieldId) {
        if (templateRule == null) {
            return bindingRule;
        }
        String leftPath = resolveSourceFieldPathTemplate(
                templateRule.getLeftPath(),
                bindingRule == null ? null : bindingRule.getLeftPath(),
                sourceFieldPath(sourceFieldId));
        return MappingConditionRule.builder()
                .leftPath(leftPath)
                .operator(templateRule.getOperator())
                .rightValue(resolveStringTemplate(
                        templateRule.getRightValue(),
                        bindingRule == null ? null : bindingRule.getRightValue(),
                        RIGHT_VALUE_PLACEHOLDER))
                .build();
    }

    private ComposeRule mergeComposeRule(ComposeRule bindingRule, ComposeRule templateRule, Long sourceFieldId) {
        if (templateRule == null) {
            return bindingRule;
        }
        List<String> sourceFieldPaths = resolveSourceFieldPathsTemplate(
                templateRule.getSourceFieldPaths(),
                bindingRule == null ? null : bindingRule.getSourceFieldPaths(),
                singletonSourceFieldPath(sourceFieldId));
        String separator = resolveStringTemplate(
                templateRule.getSeparator(),
                bindingRule == null ? null : bindingRule.getSeparator(),
                SEPARATOR_PLACEHOLDER);
        String template = resolveComposeTemplate(
                templateRule.getTemplate(),
                bindingRule == null ? null : bindingRule.getTemplate(),
                sourceFieldPaths,
                separator);
        return ComposeRule.builder()
                .type(templateRule.getType())
                .sourceFieldPaths(sourceFieldPaths)
                .separator(separator)
                .template(template)
                .build();
    }

    private TypeConversionRule mergeTypeConversionRule(TypeConversionRule bindingRule,
                                                       TypeConversionRule templateRule,
                                                       MappingRule mappingRule) {
        if (templateRule == null) {
            return bindingRule;
        }
        return TypeConversionRule.builder()
                .type(templateRule.getType())
                .sourcePattern(resolveStringTemplate(
                        templateRule.getSourcePattern(),
                        bindingRule == null ? null : bindingRule.getSourcePattern(),
                        SOURCE_PATTERN_PLACEHOLDER))
                .targetPattern(resolveStringTemplate(
                        templateRule.getTargetPattern(),
                        bindingRule == null ? null : bindingRule.getTargetPattern(),
                        TARGET_PATTERN_PLACEHOLDER))
                .scale(resolveIntegerTemplate(
                        isRuleFieldPlaceholder(mappingRule, "scale", SCALE_PLACEHOLDER),
                        templateRule.getScale(),
                        bindingRule == null ? null : bindingRule.getScale()))
                .roundingMode(resolveStringTemplate(
                        templateRule.getRoundingMode(),
                        bindingRule == null ? null : bindingRule.getRoundingMode(),
                        ROUNDING_MODE_PLACEHOLDER))
                .trueValues(resolveListTemplate(
                        templateRule.getTrueValues(),
                        bindingRule == null ? null : bindingRule.getTrueValues(),
                        TRUE_VALUES_PLACEHOLDER))
                .falseValues(resolveListTemplate(
                        templateRule.getFalseValues(),
                        bindingRule == null ? null : bindingRule.getFalseValues(),
                        FALSE_VALUES_PLACEHOLDER))
                .numberType(resolveStringTemplate(
                        templateRule.getNumberType(),
                        bindingRule == null ? null : bindingRule.getNumberType(),
                        NUMBER_TYPE_PLACEHOLDER))
                .build();
    }

    private String resolveSourceFieldPathTemplate(String templateValue, String bindingValue, String sourceFieldPath) {
        if (SOURCE_FIELD_PATH_PLACEHOLDER.equals(templateValue)) {
            return firstNotBlank(bindingValue, sourceFieldPath);
        }
        return firstNotBlank(bindingValue, sourceFieldPath, templateValue);
    }

    private List<String> resolveSourceFieldPathsTemplate(List<String> templateValues,
                                                         List<String> bindingValues,
                                                         List<String> sourceFieldPaths) {
        if (containsPlaceholder(templateValues, SOURCE_FIELD_PATHS_PLACEHOLDER)) {
            List<String> replacementValues = firstNotEmpty(bindingValues, sourceFieldPaths);
            if (CollectionUtils.isNotEmpty(replacementValues)) {
                return replacementValues;
            }
            return templateValues.stream()
                    .filter(value -> !SOURCE_FIELD_PATHS_PLACEHOLDER.equals(value))
                    .toList();
        }
        return firstNotEmpty(bindingValues, sourceFieldPaths, templateValues);
    }

    private String resolveStringTemplate(String templateValue, String bindingValue, String placeholder) {
        if (placeholder.equals(templateValue)) {
            return bindingValue;
        }
        return templateValue;
    }

    private Integer resolveIntegerTemplate(boolean templatePlaceholder, Integer templateValue, Integer bindingValue) {
        if (templatePlaceholder) {
            return bindingValue;
        }
        return templateValue;
    }

    private List<String> resolveListTemplate(List<String> templateValues,
                                             List<String> bindingValues,
                                             String placeholder) {
        if (containsPlaceholder(templateValues, placeholder)) {
            return bindingValues;
        }
        return templateValues;
    }

    private String resolveComposeTemplate(String templateValue,
                                          String bindingValue,
                                          List<String> sourceFieldPaths,
                                          String separator) {
        String resolvedTemplate = resolveStringTemplate(templateValue, bindingValue, TEMPLATE_PLACEHOLDER);
        if (hasText(resolvedTemplate)) {
            return resolvedTemplate;
        }
        if (CollectionUtils.isEmpty(sourceFieldPaths)) {
            return resolvedTemplate;
        }
        String actualSeparator = separator == null ? "" : separator;
        return sourceFieldPaths.stream()
                .map(this::resolveVariableName)
                .filter(this::hasText)
                .map(variableName -> "${" + variableName + "}")
                .collect(Collectors.joining(actualSeparator));
    }

    private String resolveVariableName(String sourceFieldPath) {
        if (sourceFieldPath == null || sourceFieldPath.isBlank()) {
            return null;
        }
        String[] parts = sourceFieldPath.replaceFirst("^/", "").split("/");
        return parts[parts.length - 1];
    }

    private boolean isRuleFieldPlaceholder(MappingRule mappingRule, String fieldName, String placeholder) {
        try {
            JsonNode ruleNode = DataMappingRequestResolver.OBJECT_MAPPER.readTree(mappingRule.getRuleConfig());
            JsonNode fieldNode = ruleNode.get(fieldName);
            return fieldNode != null && fieldNode.isTextual() && placeholder.equals(fieldNode.asText());
        } catch (Exception ex) {
            throw new IllegalArgumentException("非法映射规则配置", ex);
        }
    }

    private boolean containsPlaceholder(List<String> values, String placeholder) {
        return CollectionUtils.isNotEmpty(values) && values.contains(placeholder);
    }

    private String sourceFieldPath(Long sourceFieldId) {
        if (sourceFieldId == null) {
            return null;
        }
        ApiRequestField sourceField = apiRequestFieldRepository.getById(sourceFieldId);
        return sourceField == null ? null : sourceField.getFieldPath();
    }

    private List<String> singletonSourceFieldPath(Long sourceFieldId) {
        String sourceFieldPath = sourceFieldPath(sourceFieldId);
        return sourceFieldPath == null || sourceFieldPath.isBlank()
                ? null
                : Collections.singletonList(sourceFieldPath);
    }

    @SafeVarargs
    private final List<String> firstNotEmpty(List<String>... values) {
        for (List<String> value : values) {
            if (CollectionUtils.isNotEmpty(value)) {
                return value;
            }
        }
        return null;
    }

    private String firstNotBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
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
                || ruleConfig.getDefaultValueRule() == null
                && ruleConfig.getConditionRule() == null
                && ruleConfig.getComposeRule() == null
                && ruleConfig.getTypeConversionRule() == null;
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
     * Excel导入
     *
     * @param multipartFile: 文件
     * @return Integer
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public Boolean importExcel(MultipartFile multipartFile) throws IOException {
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
            transformTask.setRequestTransform(taskExportVo.getRequestTransform());
            transformTask.setRequestShouldReEncrypt(taskExportVo.getRequestShouldReEncrypt());
            transformTask.setResponseShouldReEncrypt(taskExportVo.getResponseShouldReEncrypt());
            transformTask.setResponseTransform(taskExportVo.getResponseTransform());
            DataMapping requestDataMapping = taskExportVo.getRequestDataMapping();
            long requestDataMappingId = IdUtil.getSnowflakeNextId();
            if (ObjectUtils.isNotEmpty(requestDataMapping)) {
                requestDataMapping.setId(requestDataMappingId);
                requestDataMapping.setTenantId(tenantId);
                requestDataMapping.setCreatedBy("admin");
                requestDataMapping.setCreatedAt(null);
                requestDataMapping.setUpdatedBy("admin");
                requestDataMapping.setUpdatedAt(null);
                List<FieldMapping> requestFieldMappingList = taskExportVo.getRequestFieldMappingList();
                if (CollectionUtils.isNotEmpty(requestFieldMappingList)) {
                    for (FieldMapping fieldMapping : requestFieldMappingList) {
                        fieldMapping.setId(null);
                        fieldMapping.setMappingId(requestDataMappingId);
                        fieldMapping.setTenantId(tenantId);
                        fieldMapping.setCreatedBy("admin");
                        fieldMapping.setCreatedAt(null);
                        fieldMapping.setUpdatedBy("admin");
                        fieldMapping.setUpdatedAt(null);
                        Api sourceApi = apiRepository.getApiByModelCode(sourceApplication.getAppId(), taskExportVo.getSourceModelCode());
                        ApiRequestField sourceField = fieldMapping.getSourceField();
                        String fieldPath = sourceField.getFieldPath();
                        ApiRequestField source = apiRequestFieldRepository.getOne(new LambdaQueryWrapper<ApiRequestField>()
                                .eq(ApiRequestField::getApiId, sourceApi.getId())
                                .eq(ApiRequestField::getFieldPath, fieldPath));
                        ArgumentAssert.notNull(source, "源API请求字段定义不存在");
                        fieldMapping.setSourceFieldId(source.getId());
                        Api targetApi = apiRepository.getApiByModelCode(targetApplication.getAppId(), taskExportVo.getTargetModelCode());

                        ApiRequestField targetField = fieldMapping.getTargetField();
                        String targetFieldPath = targetField.getFieldPath();
                        ApiRequestField target = apiRequestFieldRepository.getOne(new LambdaQueryWrapper<ApiRequestField>()
                                .eq(ApiRequestField::getApiId, targetApi.getId())
                                .eq(ApiRequestField::getFieldPath, targetFieldPath));
                        ArgumentAssert.notNull(target, "目标API请求字段定义不存在");
                        fieldMapping.setTargetFieldId(target.getId());
                        finalFieldMappingList.add(fieldMapping);
                    }
                }
                transformTask.setRequestMappingId(requestDataMappingId);
                finalDataMappingList.add(requestDataMapping);
            }

            DataMapping responseDataMapping = taskExportVo.getResponseDataMapping();
            long responseDataMappingId = IdUtil.getSnowflakeNextId();
            if (ObjectUtils.isNotEmpty(responseDataMapping)) {
                responseDataMapping.setId(responseDataMappingId);
                responseDataMapping.setTenantId(tenantId);
                responseDataMapping.setCreatedBy("admin");
                responseDataMapping.setCreatedAt(null);
                responseDataMapping.setUpdatedBy("admin");
                responseDataMapping.setUpdatedAt(null);
                List<FieldMapping> responseFieldMappingList = taskExportVo.getResponseFieldMappingList();
                if (CollectionUtils.isNotEmpty(responseFieldMappingList)) {
                    for (FieldMapping fieldMapping : responseFieldMappingList) {
                        fieldMapping.setId(null);
                        fieldMapping.setMappingId(responseDataMappingId);
                        fieldMapping.setTenantId(tenantId);
                        fieldMapping.setCreatedBy("admin");
                        fieldMapping.setCreatedAt(null);
                        fieldMapping.setUpdatedBy("admin");
                        fieldMapping.setUpdatedAt(null);
                        ApiRequestField sourceField = fieldMapping.getSourceField();
                        String fieldPath = sourceField.getFieldPath();
                        ApiRequestField source = apiRequestFieldRepository.getOne(new LambdaQueryWrapper<ApiRequestField>().eq(ApiRequestField::getFieldPath, fieldPath));
                        ArgumentAssert.notNull(source, "源API请求字段定义不存在");
                        fieldMapping.setSourceFieldId(source.getId());
                        ApiRequestField targetField = fieldMapping.getTargetField();
                        String targetFieldPath = targetField.getFieldPath();
                        ApiRequestField target = apiRequestFieldRepository.getOne(new LambdaQueryWrapper<ApiRequestField>().eq(ApiRequestField::getFieldPath, targetFieldPath));
                        ArgumentAssert.notNull(target, "目标API请求字段定义不存在");
                        fieldMapping.setTargetFieldId(target.getId());
                        finalFieldMappingList.add(fieldMapping);
                    }
                }
                transformTask.setResponseMappingId(responseDataMappingId);
                finalDataMappingList.add(responseDataMapping);
            }
            finalTransformTaskList.add(transformTask);
        }

        transformTaskRepository.deleteByTenantId(tenantId);
        dataMappingRepository.deleteByTenantId(tenantId);
        fieldMappingRepository.deleteByTenantId(tenantId);
        if (CollectionUtils.isNotEmpty(finalTransformTaskList)) {
            transformTaskRepository.saveBatch(finalTransformTaskList);
        }
        if (CollectionUtils.isNotEmpty(finalDataMappingList)) {
            dataMappingRepository.saveBatch(finalDataMappingList);
        }
        if (CollectionUtils.isNotEmpty(finalFieldMappingList)) {
            fieldMappingRepository.saveBatch(finalFieldMappingList);
        }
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
                taskExportVo.setRequestDataMapping(requestDataMapping);
                List<FieldMapping> requestFieldMappingList = fieldMappingRepository.listByMappingId(requestMappingId);
                taskExportVo.setRequestFieldMappingList(requestFieldMappingList);
                Long responseMappingId = task.getResponseMappingId();
                DataMapping responseDataMapping = dataMappingRepository.getById(responseMappingId);
                taskExportVo.setResponseDataMapping(responseDataMapping);
                List<FieldMapping> responseFieldMappingList = fieldMappingRepository.listByMappingId(responseMappingId);
                taskExportVo.setResponseFieldMappingList(responseFieldMappingList);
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
            response.setHeader("Content-disposition", "attachment;filename=" + URLEncoder.encode(filename, StandardCharsets.UTF_8.name()));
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
}
