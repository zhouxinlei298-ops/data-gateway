package org.apollo.data.gateway.domain.service.task;

import cn.hutool.core.date.DateUnit;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.http.HttpStatus;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.application.service.task.TransformTaskInstanceService;
import org.apollo.data.gateway.domain.convert.task.TransformTaskInstanceConvert;
import org.apollo.data.gateway.domain.model.dto.task.*;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskInstanceVO;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceRepository;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceTaskDataRepository;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceTaskRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskInstanceRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskLogRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.order.OrderInstance;
import org.apollo.data.gateway.infrastructure.entity.order.OrderInstanceTask;
import org.apollo.data.gateway.infrastructure.entity.order.OrderInstanceTaskData;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskInstance;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskLog;
import org.apollo.data.gateway.infrastructure.framework.datasource.DataSourceFactory;
import org.apollo.data.gateway.infrastructure.framework.datasource.RpcExecutor;
import org.apollo.data.gateway.infrastructure.framework.datasource.mapping.HttpStatement;
import org.apollo.data.gateway.infrastructure.framework.enums.HttpCommandType;
import org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.phoenix.core.base.result.ExceptionErrorCode;
import org.phoenix.core.base.result.R;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalUnit;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 数据转换任务实例 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TransformTaskInstanceServiceImpl implements TransformTaskInstanceService {

    private final TransformTaskInstanceRepository transformTaskInstanceRepository;
    private final TransformTaskRepository transformTaskRepository;
    private final TransformTaskLogRepository transformTaskLogRepository;
    private final ApiRepository apiRepository;
    @Autowired
    private DataSourceFactory dataSourceFactory;
    @Autowired
    private DataSchemaDefinitionResolver dataSchemaDefinitionResolver;
    @Autowired
    private OrderInstanceRepository orderInstanceRepository;
    @Autowired
    private OrderInstanceTaskRepository orderInstanceTaskRepository;
    @Autowired
    private OrderInstanceTaskDataRepository orderInstanceTaskDataRepository;

    /**
     * 分页条件查询
     *
     * @param transformTaskInstanceDto: 数据转换任务实例DTO对象
     * @param page:                     分页入参
     * @return Page<TransformTaskInstanceVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<TransformTaskInstanceVO> page(Page<TransformTaskInstance> page, TransformTaskInstanceDTO transformTaskInstanceDto) {
        queryPageCheck(transformTaskInstanceDto);
        LocalDate[] monthRange = transformTaskInstanceDto.getMonthRange();
        ArgumentAssert.isTrue(ArrayUtil.isNotEmpty(monthRange) && monthRange.length == 2, "日期范围查询有误，请重新输入");
        LocalDate startDate = monthRange[0];
        LocalDate endDate = monthRange[1];
        TransformTaskInstance transformTaskInstance = convertPageQueryTransformTaskInstance(transformTaskInstanceDto);
        QueryWrapper<TransformTaskInstance> queryWrapper = new QueryWrapper<>();
        queryWrapper.lambda().eq(ObjectUtils.isNotEmpty(transformTaskInstanceDto.getId()), TransformTaskInstance::getId, transformTaskInstanceDto.getId());
        queryWrapper.lambda().eq(StringUtils.isNotEmpty(transformTaskInstanceDto.getTaskId()), TransformTaskInstance::getTaskId, transformTaskInstanceDto.getTaskId());
        queryWrapper.lambda().like(StringUtils.isNotEmpty(transformTaskInstanceDto.getSourceDecryptData()), TransformTaskInstance::getSourceDecryptData, transformTaskInstanceDto.getSourceDecryptData());
        queryWrapper.lambda().like(StringUtils.isNotEmpty(transformTaskInstanceDto.getRequestUrl()), TransformTaskInstance::getRequestUrl, transformTaskInstanceDto.getRequestUrl());
        queryWrapper.lambda().eq(ObjectUtils.isNotEmpty(transformTaskInstanceDto.getStatus()), TransformTaskInstance::getStatus, transformTaskInstanceDto.getStatus());
        long daysDiff = ChronoUnit.DAYS.between(startDate, endDate);
        ArgumentAssert.isFalse(daysDiff < 0, "日期范围查询有误，开始时间不能大于结束时间");
        ArgumentAssert.isTrue(daysDiff <= 7, "日期范围有误，日期范围差值不能超过7天");
        if (daysDiff > 0) {
            queryWrapper.lambda().ge(TransformTaskInstance::getMonth, startDate);
            queryWrapper.lambda().le(TransformTaskInstance::getMonth, endDate);
        } else {
            queryWrapper.lambda().eq(TransformTaskInstance::getMonth, startDate);
        }
        buildPageQueryWrapper(transformTaskInstance, queryWrapper);
        Page<TransformTaskInstance> transformTaskInstancePage = transformTaskInstanceRepository.page(page, queryWrapper);
        return assignment(convertTransformTaskInstanceVoPage(transformTaskInstancePage));
    }

    /**
     * 分页条件检查
     *
     * @param transformTaskInstanceDto: 数据转换任务实例DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(TransformTaskInstanceDTO transformTaskInstanceDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param transformTaskInstanceDto: 数据转换任务实例DTO对象
     * @return TransformTaskInstance
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private TransformTaskInstance convertPageQueryTransformTaskInstance(TransformTaskInstanceDTO transformTaskInstanceDto) {
        TransformTaskInstance transformTaskInstance = TransformTaskInstanceConvert.INSTANCE.convertTransformTaskInstance(transformTaskInstanceDto);
        // 增加范围查询，所以该条件不生效，所以置为空
        transformTaskInstance.setMonth(null);
        return transformTaskInstance;
    }

    /**
     * 构建分页查询条件
     *
     * @param transformTaskInstance: 数据转换任务实例
     * @param queryWrapper:          查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(TransformTaskInstance transformTaskInstance, QueryWrapper<TransformTaskInstance> queryWrapper) {
        queryWrapper.lambda().orderByDesc(TransformTaskInstance::getCreatedAt);
    }

    /**
     * 分页,增强返回参数追加
     *
     * @param transformTaskInstanceVOPage: 分页显示VO
     * @return Page<TransformTaskInstance>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<TransformTaskInstanceVO> assignment(Page<TransformTaskInstanceVO> transformTaskInstanceVOPage) {
        transformTaskInstanceVOPage.getRecords().forEach(transformTaskInstanceVO -> {
        });
        return transformTaskInstanceVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<TransformTaskInstance>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<TransformTaskInstanceVO> convertTransformTaskInstanceVoPage(Page<TransformTaskInstance> page) {
        return TransformTaskInstanceConvert.INSTANCE.convertTransformTaskInstanceVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param transformTaskInstanceDto: 数据转换任务实例DTO对象
     * @return List<TransformTaskInstanceVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public List<TransformTaskInstanceVO> list(TransformTaskInstanceDTO transformTaskInstanceDto) {
        queryListCheck(transformTaskInstanceDto);
        LocalDate[] monthRange = transformTaskInstanceDto.getMonthRange();
        ArgumentAssert.isTrue(ArrayUtil.isNotEmpty(monthRange) && monthRange.length == 2, "日期范围有误，请重新输入");
        LocalDate startDate = monthRange[0];
        LocalDate endDate = monthRange[1];
        TransformTaskInstance transformTaskInstance = convertTransformTaskInstanceListQuery(transformTaskInstanceDto);
        QueryWrapper<TransformTaskInstance> queryWrapper = new QueryWrapper<>(transformTaskInstance);
        long daysDiff = ChronoUnit.DAYS.between(startDate, endDate);
        ArgumentAssert.isFalse(daysDiff < 0, "日期范围查询有误，开始时间不能大于结束时间");
        ArgumentAssert.isTrue(daysDiff <= 7, "日期范围有误，日期范围差值不能超过7天");
        if (daysDiff > 0) {
            queryWrapper.lambda().ge(TransformTaskInstance::getMonth, startDate);
            queryWrapper.lambda().le(TransformTaskInstance::getMonth, endDate);
        } else {
            queryWrapper.lambda().eq(TransformTaskInstance::getMonth, startDate);
        }
        buildListQueryWrapper(transformTaskInstance, queryWrapper);
        List<TransformTaskInstance> transformTaskInstanceList = transformTaskInstanceRepository.list(queryWrapper);
        List<TransformTaskInstanceVO> transformTaskInstanceVoList = convertTransformTaskInstanceVoList(transformTaskInstanceList);
        return assignment(transformTaskInstanceVoList);
    }

    /**
     * 集合条件检查
     *
     * @param transformTaskInstanceDto: 数据转换任务实例DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(TransformTaskInstanceDTO transformTaskInstanceDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param transformTaskInstanceDto: 数据转换任务实例DTO对象
     * @return Page<TransformTaskInstance>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private TransformTaskInstance convertTransformTaskInstanceListQuery(TransformTaskInstanceDTO transformTaskInstanceDto) {
        TransformTaskInstance transformTaskInstance = TransformTaskInstanceConvert.INSTANCE.convertTransformTaskInstance(transformTaskInstanceDto);
        transformTaskInstance.setMonth(null);
        return transformTaskInstance;
    }

    /**
     * 构建列表查询条件
     *
     * @param transformTaskInstance: 数据转换任务实例
     * @param queryWrapper:          查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(TransformTaskInstance transformTaskInstance, QueryWrapper<TransformTaskInstance> queryWrapper) {
        queryWrapper.lambda().orderByDesc(TransformTaskInstance::getCreatedAt);
    }

    /**
     * 列表显示模型转换
     *
     * @param transformTaskInstanceList: 数据转换任务实例列表
     * @return List<TransformTaskInstanceVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<TransformTaskInstanceVO> convertTransformTaskInstanceVoList(List<TransformTaskInstance> transformTaskInstanceList) {
        return TransformTaskInstanceConvert.INSTANCE.convertTransformTaskInstanceVoList(transformTaskInstanceList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param transformTaskInstanceVoList: 数据转换任务实例VO列表
     * @return List<TransformTaskInstance>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private List<TransformTaskInstanceVO> assignment(List<TransformTaskInstanceVO> transformTaskInstanceVoList) {
        transformTaskInstanceVoList.forEach(transformTaskInstanceVO -> {
        });
        return transformTaskInstanceVoList;
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return TransformTaskInstanceVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public TransformTaskInstanceVO getById(Long id, LocalDate month) {
        TransformTaskInstance transformTaskInstance = transformTaskInstanceRepository.getOne(
                new LambdaQueryWrapper<TransformTaskInstance>().eq(TransformTaskInstance::getId, id)
                        .eq(TransformTaskInstance::getMonth, month));
        TransformTaskInstanceVO transformTaskInstanceVo = convertTransformTaskInstanceVo(transformTaskInstance);
        return assignment(transformTaskInstanceVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param transformTaskInstance: 数据转换任务实例
     * @return TransformTaskInstanceVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private TransformTaskInstanceVO convertTransformTaskInstanceVo(TransformTaskInstance transformTaskInstance) {
        return TransformTaskInstanceConvert.INSTANCE.convertTransformTaskInstanceVo(transformTaskInstance);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param transformTaskInstanceVO: 数据转换任务实例VO
     * @return TransformTaskInstance
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private TransformTaskInstanceVO assignment(TransformTaskInstanceVO transformTaskInstanceVO) {
        return transformTaskInstanceVO;
    }

    /**
     * 新增数据转换任务实例
     *
     * @param transformTaskInstanceSaveDto 数据转换任务实例新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean save(TransformTaskInstanceSaveDTO transformTaskInstanceSaveDto) {
        saveCheck(transformTaskInstanceSaveDto);
        TransformTaskInstance transformTaskInstance = convertTransformTaskInstanceSaveModel(transformTaskInstanceSaveDto);
        return transformTaskInstanceRepository.save(transformTaskInstance);
    }

    /**
     * 保存检查
     *
     * @param transformTaskInstanceSaveDto: 数据转换任务实例保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(TransformTaskInstanceSaveDTO transformTaskInstanceSaveDto) {

    }

    /**
     * 新增模型转换
     *
     * @param transformTaskInstanceSaveDto: 数据转换任务实例保存Dto
     * @return TransformTaskInstance
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private TransformTaskInstance convertTransformTaskInstanceSaveModel(TransformTaskInstanceSaveDTO transformTaskInstanceSaveDto) {
        return TransformTaskInstanceConvert.INSTANCE.convertTransformTaskInstance(transformTaskInstanceSaveDto);
    }

    /**
     * 修改数据转换任务实例
     *
     * @param transformTaskInstanceUpdateDto 数据转换任务实例修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean updateById(TransformTaskInstanceUpdateDTO transformTaskInstanceUpdateDto) {
        updateCheck(transformTaskInstanceUpdateDto);
        TransformTaskInstance transformTaskInstance = convertUpdateTransformTaskInstanceModel(transformTaskInstanceUpdateDto);
        LambdaUpdateWrapper<TransformTaskInstance> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(transformTaskInstance, lambdaUpdateWrapper);
        return transformTaskInstanceRepository.update(transformTaskInstance, lambdaUpdateWrapper);
    }

    /**
     * 更新检查
     *
     * @param transformTaskInstanceUpdateDto: 数据转换任务实例更新对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(TransformTaskInstanceUpdateDTO transformTaskInstanceUpdateDto) {

    }

    /**
     * 构建修改条件
     *
     * @param transformTaskInstance: 数据转换任务实例
     * @param updateWrapper:         更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(TransformTaskInstance transformTaskInstance, LambdaUpdateWrapper<TransformTaskInstance> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(TransformTaskInstance::getId, transformTaskInstance.getId());
        updateWrapper.eq(TransformTaskInstance::getMonth, transformTaskInstance.getMonth());
    }

    /**
     * 修改模型转换
     *
     * @param transformTaskInstanceUpdateDto: 数据转换任务实例更新对象
     * @return TransformTaskInstance
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public TransformTaskInstance convertUpdateTransformTaskInstanceModel(TransformTaskInstanceUpdateDTO transformTaskInstanceUpdateDto) {
        ArgumentAssert.notNull(transformTaskInstanceUpdateDto.getId(), "id不能为空");
        return TransformTaskInstanceConvert.INSTANCE.convertTransformTaskInstance(transformTaskInstanceUpdateDto);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public R executeData(TransformTaskInstanceExecuteDataDTO executeDataDto) {
        Long id = executeDataDto.getId();
        LocalDate month = executeDataDto.getMonth();
        TransformTaskInstance instance = transformTaskInstanceRepository.getOne(new LambdaQueryWrapper<TransformTaskInstance>()
                .eq(TransformTaskInstance::getId, id)
                .eq(TransformTaskInstance::getMonth, month));
        ArgumentAssert.notNull(instance, "任务实例不存在");
        Long instanceId = instance.getId();
        String taskId = instance.getTaskId();
        TransformTask transformTask = transformTaskRepository.getByTaskId(taskId);
        String targetAppId = transformTask.getTargetAppId();
        String targetModelCode = transformTask.getTargetModelCode();
        Api api = apiRepository.getApiByModelCode(targetAppId, targetModelCode);
        ArgumentAssert.notNull(api, "API接口不存在");
        LocalDateTime startTime = LocalDateTime.now();
        TransformTaskLog transformTaskLog = new TransformTaskLog();
        transformTaskLog.setMonth(month);
        transformTaskLog.setRequestId(IdUtil.getSnowflakeNextId());
        transformTaskLog.setTaskId(instance.getTaskId());
        transformTaskLog.setInstanceId(instanceId);
        transformTaskLog.setModelCode(transformTask.getTargetModelCode());
        transformTaskLog.setModelName(transformTask.getTargetModelName());
        String requestUrl = executeDataDto.getRequestUrl();
        transformTaskLog.setRequestUrl(requestUrl);
        transformTaskLog.setRequestMethod(instance.getRequestMethod());
        transformTaskLog.setRequestTime(startTime);

        try {
            RpcTypeEnum rpcType = RpcTypeEnum.get(executeDataDto.getRpcType());
            ArgumentAssert.notNull(rpcType, "未知RPC类型");
            RpcExecutor executor = dataSourceFactory.getExecutor(rpcType);
            HttpCommandType commandType = HttpCommandType.get(instance.getRequestMethod());
            HttpStatement statement = new HttpStatement(requestUrl, commandType, false);

            String requestHeaders = executeDataDto.getRequestHeaders();
            String requestBody = executeDataDto.getTargetData();

            Map<String, String> headerMap = JsonUtils.getJson().toMap(requestHeaders, String.class);
            Map<String, Object> paramMap = JsonUtils.getJson().toMap(requestBody, Object.class);
            transformTaskLog.setRequestHeaders(JsonUtils.getJson().toJson(headerMap));
            transformTaskLog.setRequestBody(JsonUtils.getJson().toJson(paramMap));

            log.debug("开始执行HTTP请求: {} {}", commandType, requestUrl);

            String responseBody = executor.exec(transformTask.getTargetAppName(), statement, headerMap, paramMap);
            transformTaskLog.setResponseBody(responseBody);

            String responseStructureDefinition = api.getResponseStructureDefinition();
            Map<String, Object> responseMap = JsonUtils.getJson().toMap(responseBody, Object.class);
            R responseResult = dataSchemaDefinitionResolver.responseToResult(responseStructureDefinition, responseMap);

            LocalDateTime endTime = LocalDateTime.now();
            long duration = ChronoUnit.MILLIS.between(startTime, endTime);
            if (responseResult.isSuccess()) {
                log.debug("HTTP请求成功: {} {}, 耗时 {}ms",
                        commandType,
                        requestUrl,
                        duration
                );

                transformTaskLog.setResponseStatus(HttpStatus.HTTP_OK);
                transformTaskLog.setErrorMessage("");
                transformTaskLog.setErrorCode("");
                // 成功状态
                instance.setStatus(3);
            } else {
                log.warn("HTTP请求失败: {} {}, 错误码: {}, 错误信息: {}",
                        commandType,
                        requestUrl,
                        responseResult.getErrorCode(),
                        responseResult.getErrorMessage()
                );

                transformTaskLog.setResponseStatus(HttpStatus.HTTP_INTERNAL_ERROR);
                transformTaskLog.setErrorCode(responseResult.getErrorCode());
                transformTaskLog.setErrorMessage(responseResult.getErrorMessage());
                // 失败状态
                instance.setStatus(4);
            }

            transformTaskLog.setResponseTime(endTime);
            transformTaskLog.setDuration(duration);

        } catch (Exception e) {
            log.error("执行HTTP请求时发生异常: {} {} {}", instance.getRequestMethod(), requestUrl, e.getMessage());
            long duration = ChronoUnit.MILLIS.between(startTime, LocalDateTime.now());
            transformTaskLog.setErrorCode(ExceptionErrorCode.INTERNAL_SERVER_ERROR.getErrorCode());
            transformTaskLog.setErrorMessage(e.getMessage());
            transformTaskLog.setResponseStatus(HttpStatus.HTTP_INTERNAL_ERROR);
            transformTaskLog.setResponseTime(LocalDateTime.now());
            transformTaskLog.setDuration(duration);
            // 失败状态
            instance.setStatus(4);
            return R.failDetail(ExceptionErrorCode.RPC_SERVICE_EXCEPTION.getErrorCode(), e.getMessage());
        } finally {
            instance.setRetryCount(instance.getRetryCount() + 1);
            transformTaskInstanceRepository.update(instance,
                    new LambdaQueryWrapper<TransformTaskInstance>()
                            .eq(TransformTaskInstance::getId, instanceId)
                            .eq(TransformTaskInstance::getMonth, month));
            transformTaskLogRepository.save(transformTaskLog);

            OrderInstanceTaskData orderInstanceTaskData = orderInstanceTaskDataRepository.getByTaskInstanceId(instanceId);
            if (ObjectUtils.isNotEmpty(orderInstanceTaskData)) {
                OrderInstanceTask orderInstanceTask = orderInstanceTaskRepository.getById(orderInstanceTaskData.getOrderInstanceTaskId());
                if (ObjectUtils.isNotEmpty(orderInstanceTask)) {
                    boolean hasFailure = instance.getStatus() != null && instance.getStatus() == 4;
                    if (hasFailure) {
                        orderInstanceTask.setTaskStatus(4);
                        orderInstanceTask.setTaskComment("推送失败");
                    } else {
                        orderInstanceTask.setTaskStatus(3);
                        orderInstanceTask.setTaskComment("推送成功");
                        orderInstanceTask.setFinishTime(LocalDateTime.now());
                    }
                    if (orderInstanceTask.getTaskType() != null
                            && orderInstanceTask.getTaskType() == 3
                            && !hasFailure) {
                        OrderInstance updateData = new OrderInstance();
                        updateData.setId(orderInstanceTask.getOrderInstanceId());
                        updateData.setOrderStatus(true);
                        orderInstanceRepository.updateById(updateData);
                        log.debug("订单实例 {} 状态已更新为完成", orderInstanceTask.getOrderInstanceId());
                    }
                    // 持久化任务状态
                    orderInstanceTaskRepository.updateById(orderInstanceTask);
                }
            }

        }

        return R.success(Boolean.TRUE);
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
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean deleteById(Long id, LocalDate month) {
        transformTaskLogRepository.remove(new LambdaQueryWrapper<TransformTaskLog>()
                .eq(TransformTaskLog::getInstanceId, id)
                .eq(TransformTaskLog::getMonth, month));
        return transformTaskInstanceRepository.remove(new LambdaQueryWrapper<TransformTaskInstance>().eq(TransformTaskInstance::getId, id)
                .eq(TransformTaskInstance::getMonth, month));
    }

    @Override
    public boolean clearTaskInstance(ClearTaskInstanceDTO clearTaskInstanceDto) {
        LocalDate startDate = LocalDate.of(2025, 1, 1);
        LocalDate endDate = LocalDate.now().minusDays(clearTaskInstanceDto.getClearType());
        transformTaskInstanceRepository.remove(new LambdaQueryWrapper<TransformTaskInstance>()
                .ge(TransformTaskInstance::getMonth, startDate)
                .lt(TransformTaskInstance::getMonth, endDate));
        if (clearTaskInstanceDto.getClearLog() != null && clearTaskInstanceDto.getClearLog()) {
            transformTaskLogRepository.remove(new LambdaQueryWrapper<TransformTaskLog>()
                    .ge(TransformTaskLog::getMonth, startDate)
                    .lt(TransformTaskLog::getMonth, endDate));
        }
        return true;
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
    public Integer importExcel(MultipartFile multipartFile) {
        return 0;
    }

    /**
     * Excel导出
     *
     * @param transformTaskInstanceDto 数据转换任务实例导出DTO
     * @param response                 http response
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public void exportData(TransformTaskInstanceDTO transformTaskInstanceDto, HttpServletResponse response) {

    }
}

