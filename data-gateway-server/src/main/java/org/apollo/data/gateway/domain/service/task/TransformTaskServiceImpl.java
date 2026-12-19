package org.apollo.data.gateway.domain.service.task;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.lock.annotation.DistributedLock;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.application.service.task.TransformTaskService;
import org.apollo.data.gateway.domain.convert.task.TransformTaskConvert;
import org.apollo.data.gateway.domain.model.dto.task.TaskFieldMappingDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskSaveDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.task.*;
import org.apollo.data.gateway.domain.repository.api.ApiRequestFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ApiResponseFieldRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.mapping.DataMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
import org.apollo.data.gateway.infrastructure.entity.api.Model;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.entity.mapping.DataMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.enums.ImportModeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.MappingTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.mapping.*;
import org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockFailureStrategy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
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

    private final TransformTaskRepository transformTaskRepository;
    private final DataMappingRepository dataMappingRepository;
    private final FieldMappingRepository fieldMappingRepository;
    private final ApiRequestFieldRepository apiRequestFieldRepository;
    private final ApiResponseFieldRepository apiResponseFieldRepository;
    private final ApplicationRepository applicationRepository;
    private final TransformTaskMutationSupport mutationSupport;
    private final TransformTaskExcelImporter excelImporter;
    private final TransformTaskExcelExporter excelExporter;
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
    @DistributedLock(
            name = "transform-task-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).transformTaskKey(T(com.github.sparkzxl.core.context.RequestLocalContextHolder).getTenantId())",
            expire = 30_000,
            acquireTimeout = 3_000,
            failureStrategy = ManagementLockFailureStrategy.class
    )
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
        ApiBindingPair apiBindingPair = mutationSupport.resolveTaskApis(
                sourceAppId,
                transformTaskSaveDto.getSourceModelCode(),
                targetAppId,
                transformTaskSaveDto.getTargetModelCode());
        transformTask.setSourceApiId(apiBindingPair.sourceApi().getId());
        transformTask.setTargetApiId(apiBindingPair.targetApi().getId());
        Model sourceModel = mutationSupport.resolveApiModel(sourceApplication.getAppType(), transformTaskSaveDto.getSourceModelCode(), "源模型不存在");
        Model targetModel = mutationSupport.resolveApiModel(targetApplication.getAppType(), transformTaskSaveDto.getTargetModelCode(), "目标模型不存在");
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
            mutationSupport.validateUniqueFieldMappings("请求", requestFieldMappingList);
            validateFieldMappingOwnership(requestFieldMappingList, apiBindingPair.sourceApi(),
                    apiBindingPair.targetApi(), MappingTypeEnum.REQUEST, "请求");
            // ME-5 批次预加载：一次批量查询循环内需要的规则与源字段，消除循环 getById
            TransformTaskMutationSupport.FieldMappingConfigBatch requestConfigBatch =
                    mutationSupport.preloadFieldMappingConfig(requestFieldMappingList);
            for (TaskFieldMappingDTO taskFieldMappingDto : requestFieldMappingList) {
                FieldMapping fieldMapping = new FieldMapping();
                fieldMapping.setMappingId(requestMappingId);
                mutationSupport.fillFieldMappingConfig(fieldMapping, taskFieldMappingDto, requestConfigBatch);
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
            mutationSupport.validateUniqueFieldMappings("响应", responseFieldMappingList);
            validateFieldMappingOwnership(responseFieldMappingList, apiBindingPair.sourceApi(),
                    apiBindingPair.targetApi(), MappingTypeEnum.RESPONSE, "响应");
            // ME-5 批次预加载：一次批量查询循环内需要的规则与源字段，消除循环 getById
            TransformTaskMutationSupport.FieldMappingConfigBatch responseConfigBatch =
                    mutationSupport.preloadFieldMappingConfig(responseFieldMappingList);
            for (TaskFieldMappingDTO taskFieldMappingDto : responseFieldMappingList) {
                FieldMapping fieldMapping = new FieldMapping();
                fieldMapping.setMappingId(responseMappingId);
                mutationSupport.fillFieldMappingConfig(fieldMapping, taskFieldMappingDto, responseConfigBatch);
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
        mutationSupport.validateTargetParamRuleSchema(transformTaskSaveDto.getTargetParamRuleSchema(), "任务");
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
    @DistributedLock(
            name = "transform-task-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).transformTaskKey(T(com.github.sparkzxl.core.context.RequestLocalContextHolder).getTenantId())",
            expire = 30_000,
            acquireTimeout = 3_000,
            failureStrategy = ManagementLockFailureStrategy.class
    )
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
        ApiBindingPair apiBindingPair = mutationSupport.resolveTaskApis(
                sourceAppId,
                transformTaskUpdateDto.getSourceModelCode(),
                targetAppId,
                transformTaskUpdateDto.getTargetModelCode());
        transformTask.setSourceApiId(apiBindingPair.sourceApi().getId());
        transformTask.setTargetApiId(apiBindingPair.targetApi().getId());
        Model sourceModel = mutationSupport.resolveApiModel(sourceApplication.getAppType(), transformTaskUpdateDto.getSourceModelCode(), "源模型不存在");
        Model targetModel = mutationSupport.resolveApiModel(targetApplication.getAppType(), transformTaskUpdateDto.getTargetModelCode(), "目标模型不存在");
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
            mutationSupport.validateUniqueFieldMappings("请求", requestFieldMappingList);
            validateFieldMappingOwnership(requestFieldMappingList, apiBindingPair.sourceApi(),
                    apiBindingPair.targetApi(), MappingTypeEnum.REQUEST, "请求");
            // ME-5 批次预加载：一次批量查询循环内需要的规则与源字段，消除循环 getById
            TransformTaskMutationSupport.FieldMappingConfigBatch requestConfigBatch =
                    mutationSupport.preloadFieldMappingConfig(requestFieldMappingList);
            for (TaskFieldMappingDTO taskFieldMappingDto : requestFieldMappingList) {
                FieldMapping fieldMapping = new FieldMapping();
                fieldMapping.setMappingId(requestMappingId);
                mutationSupport.fillFieldMappingConfig(fieldMapping, taskFieldMappingDto, requestConfigBatch);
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
            mutationSupport.validateUniqueFieldMappings("响应", responseFieldMappingList);
            validateFieldMappingOwnership(responseFieldMappingList, apiBindingPair.sourceApi(),
                    apiBindingPair.targetApi(), MappingTypeEnum.RESPONSE, "响应");
            // ME-5 批次预加载：一次批量查询循环内需要的规则与源字段，消除循环 getById
            TransformTaskMutationSupport.FieldMappingConfigBatch responseConfigBatch =
                    mutationSupport.preloadFieldMappingConfig(responseFieldMappingList);
            for (TaskFieldMappingDTO taskFieldMappingDto : responseFieldMappingList) {
                FieldMapping fieldMapping = new FieldMapping();
                fieldMapping.setMappingId(responseMappingId);
                mutationSupport.fillFieldMappingConfig(fieldMapping, taskFieldMappingDto, responseConfigBatch);
                fieldMappingList.add(fieldMapping);
            }
        } else {
            // 关闭响应转换时清空映射配置ID，避免悬空外键指向已被 clearFieldMappingData 删除的记录
            transformTask.setResponseMappingId(null);
        }

        // 全部校验通过后才删除旧映射数据：校验失败路径不产生无效DELETE与事务回滚开销
        mutationSupport.clearFieldMappingData(originalTransformTask);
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
        if (mutationSupport.hasText(transformTaskUpdateDto.getTaskId())) {
            ArgumentAssert.isTrue(originalTransformTask.getTaskId().equals(transformTaskUpdateDto.getTaskId()),
                    "taskId不允许修改");
        }
        mutationSupport.validateTargetParamRuleSchema(transformTaskUpdateDto.getTargetParamRuleSchema(), "任务");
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
            taskCacheKeys.forEach(taskCacheKey -> mutationSupport.clearTransformTaskCacheQuietly(
                    taskCacheKey.appId(), taskCacheKey.modelCode()));
            if (CollectionUtils.isNotEmpty(originalMappingIds)) {
                originalMappingIds.forEach(mutationSupport::clearFieldMappingCacheQuietly);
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
    @DistributedLock(
            name = "transform-task-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).transformTaskKey(T(com.github.sparkzxl.core.context.RequestLocalContextHolder).getTenantId())",
            expire = 30_000,
            acquireTimeout = 3_000,
            failureStrategy = ManagementLockFailureStrategy.class
    )
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        TransformTask transformTask = transformTaskRepository.getById(id);
        if (ObjectUtils.isNotEmpty(transformTask)) {
            mutationSupport.clearFieldMappingData(transformTask);
            boolean removed = transformTaskRepository.removeById(id);
            if (removed) {
                registerTaskCacheInvalidation(transformTask, null, mappingIdsOf(transformTask));
            }
            return removed;
        }
        return Boolean.TRUE;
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
            name = "transform-task-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).transformTaskKey(T(com.github.sparkzxl.core.context.RequestLocalContextHolder).getTenantId())",
            expire = 360_000,
            acquireTimeout = 3_000,
            failureStrategy = ManagementLockFailureStrategy.class
    )
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public Boolean importExcel(MultipartFile multipartFile, String importMode) throws IOException {
        String tenantId = RequestLocalContextHolder.getTenantId();
        ArgumentAssert.notEmpty(tenantId, "租户上下文不能为空");
        ImportModeEnum importModeEnum = ObjectUtils.isEmpty(importMode) ? ImportModeEnum.UPDATE_COVER : ImportModeEnum.get(importMode);
        ArgumentAssert.notNull(importModeEnum, "导入方式不正确");
        return excelImporter.importExcel(multipartFile, importMode);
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
        excelExporter.exportData(transformTaskDto, response);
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


}
