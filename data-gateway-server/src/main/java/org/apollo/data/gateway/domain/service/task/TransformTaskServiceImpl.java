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
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskSaveDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.task.*;
import org.apollo.data.gateway.domain.repository.mapping.DataMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.domain.service.mapping.SchemaRuleBindingService;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.mapping.DataMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.enums.ImportModeEnum;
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
    private final TransformTaskMutationSupport mutationSupport;
    private final TaskBindingResolver taskBindingResolver;
    private final TaskMappingBuilder taskMappingBuilder;
    private final TransformTaskExcelImporter excelImporter;
    private final TransformTaskExcelExporter excelExporter;
    private final SchemaRuleBindingService schemaRuleBindingService;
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
        Page<TransformTaskVO> voPage = convertTransformTaskVoPage(transformTaskPage);
        schemaRuleBindingService.populateTaskCodes(transformTaskPage.getRecords(), voPage.getRecords());
        return assignment(voPage);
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
        schemaRuleBindingService.populateTaskCodes(transformTaskList, transformTaskVoList);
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
        if (transformTask != null) {
            schemaRuleBindingService.populateTaskCodes(java.util.List.of(transformTask),
                    java.util.List.of(transformTaskVo));
        }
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
        // R-02 绑定解析：源/目标应用、API 绑定对与模型解析并回填实体（原公共段抽至组件）
        TaskBindingResolver.TaskBindingContext binding = taskBindingResolver.resolveAndApply(transformTask,
                transformTaskSaveDto.getSourceAppId(),
                transformTaskSaveDto.getSourceModelCode(),
                transformTaskSaveDto.getTargetAppId(),
                transformTaskSaveDto.getTargetModelCode());
        schemaRuleBindingService.bindTask(transformTask, null,
                transformTaskSaveDto.getTargetParamRuleTemplateCode());
        // R-02 映射构建：请求/响应数据映射与字段映射构建（原公共段抽至组件；save 关闭转换不清映射ID）
        TaskMappingBuilder.TaskMappingBuildResult mappings = taskMappingBuilder.build(transformTask, binding,
                transformTaskSaveDto.getRequestFieldMappingList(),
                transformTaskSaveDto.getResponseFieldMappingList(),
                false);

        saveTaskMappings(mappings);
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
        ArgumentAssert.notEmpty(transformTaskSaveDto.getSourceModelCode(), "源数据模型不能为空");
        ArgumentAssert.notEmpty(transformTaskSaveDto.getTargetModelCode(), "目标数据模型不能为空");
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
        // R-02 绑定解析：源/目标应用、API 绑定对与模型解析并回填实体（原公共段抽至组件）
        TaskBindingResolver.TaskBindingContext binding = taskBindingResolver.resolveAndApply(transformTask,
                transformTaskUpdateDto.getSourceAppId(),
                transformTaskUpdateDto.getSourceModelCode(),
                transformTaskUpdateDto.getTargetAppId(),
                transformTaskUpdateDto.getTargetModelCode());
        schemaRuleBindingService.bindTask(transformTask, originalTransformTask,
                transformTaskUpdateDto.getTargetParamRuleTemplateCode());
        // R-02 映射构建：请求/响应数据映射与字段映射构建（原公共段抽至组件；update 关闭转换时清空映射ID）
        TaskMappingBuilder.TaskMappingBuildResult mappings = taskMappingBuilder.build(transformTask, binding,
                transformTaskUpdateDto.getRequestFieldMappingList(),
                transformTaskUpdateDto.getResponseFieldMappingList(),
                true);

        // 全部校验通过后才删除旧映射数据：校验失败路径不产生无效DELETE与事务回滚开销
        mutationSupport.clearFieldMappingData(originalTransformTask);
        saveTaskMappings(mappings);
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
        ArgumentAssert.notEmpty(transformTaskUpdateDto.getSourceModelCode(), "源数据模型不能为空");
        ArgumentAssert.notEmpty(transformTaskUpdateDto.getTargetModelCode(), "目标数据模型不能为空");
        // taskId是任务实例与日志的全链路关联键，修改会导致历史实例失联，禁止变更
        if (mutationSupport.hasText(transformTaskUpdateDto.getTaskId())) {
            ArgumentAssert.isTrue(originalTransformTask.getTaskId().equals(transformTaskUpdateDto.getTaskId()),
                    "taskId不允许修改");
        }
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
     * 持久化映射构建产物：数据映射与字段映射批量保存（save/update 共用尾部）。
     *
     * @param mappings 映射构建产物
     */
    private void saveTaskMappings(TaskMappingBuilder.TaskMappingBuildResult mappings) {
        if (CollectionUtils.isNotEmpty(mappings.dataMappingList())) {
            dataMappingRepository.saveBatch(mappings.dataMappingList());
        }

        if (CollectionUtils.isNotEmpty(mappings.fieldMappingList())) {
            fieldMappingRepository.saveBatch(mappings.fieldMappingList());
        }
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
