package org.apollo.data.gateway.domain.service.task;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.application.service.task.TransformTaskLogService;
import org.apollo.data.gateway.domain.convert.task.TransformTaskLogConvert;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskLogDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskLogSaveDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskLogUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskLogVO;
import org.apollo.data.gateway.domain.repository.task.TransformTaskLogRepository;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskInstance;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskLog;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.time.LocalDate;
import java.util.List;

/**
 * <p>
 * 任务调用日志 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TransformTaskLogServiceImpl implements TransformTaskLogService {

    private final TransformTaskLogRepository transformTaskLogRepository;

    /**
     * 分页条件查询
     *
     * @param transformTaskLogDto: 任务调用日志DTO对象
     * @param page:                分页入参
     * @return Page<TransformTaskLogVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<TransformTaskLogVO> page(Page<TransformTaskLog> page, TransformTaskLogDTO transformTaskLogDto) {
        queryPageCheck(transformTaskLogDto);
        TransformTaskLog transformTaskLog = convertPageQueryTransformTaskLog(transformTaskLogDto);
        QueryWrapper<TransformTaskLog> queryWrapper = new QueryWrapper<>(transformTaskLog);
        buildPageQueryWrapper(transformTaskLog, queryWrapper);
        if (ObjectUtils.isNotEmpty(transformTaskLogDto.getMonth())) {
            queryWrapper.lambda().eq(TransformTaskLog::getMonth, transformTaskLogDto.getMonth());
        }else {
            queryWrapper.lambda().eq(TransformTaskLog::getMonth, LocalDate.now());
        }
        Page<TransformTaskLog> transformTaskLogPage = transformTaskLogRepository.page(page, queryWrapper);
        return assignment(convertTransformTaskLogVoPage(transformTaskLogPage));
    }

    /**
     * 分页条件检查
     *
     * @param transformTaskLogDto: 任务调用日志DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(TransformTaskLogDTO transformTaskLogDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param transformTaskLogDto: 任务调用日志DTO对象
     * @return TransformTaskLog
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private TransformTaskLog convertPageQueryTransformTaskLog(TransformTaskLogDTO transformTaskLogDto) {
        return TransformTaskLogConvert.INSTANCE.convertTransformTaskLog(transformTaskLogDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param transformTaskLog: 任务调用日志
     * @param queryWrapper:     查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(TransformTaskLog transformTaskLog, QueryWrapper<TransformTaskLog> queryWrapper) {
        queryWrapper.lambda().orderByDesc(TransformTaskLog::getCreatedAt);
    }

    /**
     * 分页,增强返回参数追加
     *
     * @param transformTaskLogVOPage: 分页显示VO
     * @return Page<TransformTaskLog>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<TransformTaskLogVO> assignment(Page<TransformTaskLogVO> transformTaskLogVOPage) {
        transformTaskLogVOPage.getRecords().forEach(transformTaskLogVO -> {
        });
        return transformTaskLogVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<TransformTaskLog>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<TransformTaskLogVO> convertTransformTaskLogVoPage(Page<TransformTaskLog> page) {
        return TransformTaskLogConvert.INSTANCE.convertTransformTaskLogVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param transformTaskLogDto: 任务调用日志DTO对象
     * @return List<TransformTaskLogVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public List<TransformTaskLogVO> list(TransformTaskLogDTO transformTaskLogDto) {
        queryListCheck(transformTaskLogDto);
        TransformTaskLog transformTaskLog = convertTransformTaskLogListQuery(transformTaskLogDto);
        QueryWrapper<TransformTaskLog> queryWrapper = new QueryWrapper<>(transformTaskLog);
        buildListQueryWrapper(transformTaskLog, queryWrapper);
        List<TransformTaskLog> transformTaskLogList = transformTaskLogRepository.list(queryWrapper);
        List<TransformTaskLogVO> transformTaskLogVoList = convertTransformTaskLogVoList(transformTaskLogList);
        return assignment(transformTaskLogVoList);
    }

    /**
     * 集合条件检查
     *
     * @param transformTaskLogDto: 任务调用日志DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(TransformTaskLogDTO transformTaskLogDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param transformTaskLogDto: 任务调用日志DTO对象
     * @return Page<TransformTaskLog>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private TransformTaskLog convertTransformTaskLogListQuery(TransformTaskLogDTO transformTaskLogDto) {
        return TransformTaskLogConvert.INSTANCE.convertTransformTaskLog(transformTaskLogDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param transformTaskLog: 任务调用日志
     * @param queryWrapper:     查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(TransformTaskLog transformTaskLog, QueryWrapper<TransformTaskLog> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param transformTaskLogList: 任务调用日志列表
     * @return List<TransformTaskLogVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<TransformTaskLogVO> convertTransformTaskLogVoList(List<TransformTaskLog> transformTaskLogList) {
        return TransformTaskLogConvert.INSTANCE.convertTransformTaskLogVoList(transformTaskLogList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param transformTaskLogVoList: 任务调用日志VO列表
     * @return List<TransformTaskLog>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private List<TransformTaskLogVO> assignment(List<TransformTaskLogVO> transformTaskLogVoList) {
        transformTaskLogVoList.forEach(transformTaskLogVO -> {
        });
        return transformTaskLogVoList;
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return TransformTaskLogVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public TransformTaskLogVO getById(Long id) {
        TransformTaskLog transformTaskLog = transformTaskLogRepository.getById(id);
        TransformTaskLogVO transformTaskLogVo = convertTransformTaskLogVo(transformTaskLog);
        return assignment(transformTaskLogVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param transformTaskLog: 任务调用日志
     * @return TransformTaskLogVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private TransformTaskLogVO convertTransformTaskLogVo(TransformTaskLog transformTaskLog) {
        return TransformTaskLogConvert.INSTANCE.convertTransformTaskLogVo(transformTaskLog);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param transformTaskLogVO: 任务调用日志VO
     * @return TransformTaskLog
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private TransformTaskLogVO assignment(TransformTaskLogVO transformTaskLogVO) {
        return transformTaskLogVO;
    }

    /**
     * 新增任务调用日志
     *
     * @param transformTaskLogSaveDto 任务调用日志新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean save(TransformTaskLogSaveDTO transformTaskLogSaveDto) {
        saveCheck(transformTaskLogSaveDto);
        TransformTaskLog transformTaskLog = convertTransformTaskLogSaveModel(transformTaskLogSaveDto);
        return transformTaskLogRepository.save(transformTaskLog);
    }

    /**
     * 保存检查
     *
     * @param transformTaskLogSaveDto: 任务调用日志保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(TransformTaskLogSaveDTO transformTaskLogSaveDto) {

    }

    /**
     * 新增模型转换
     *
     * @param transformTaskLogSaveDto: 任务调用日志保存Dto
     * @return TransformTaskLog
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private TransformTaskLog convertTransformTaskLogSaveModel(TransformTaskLogSaveDTO transformTaskLogSaveDto) {
        return TransformTaskLogConvert.INSTANCE.convertTransformTaskLog(transformTaskLogSaveDto);
    }

    /**
     * 修改任务调用日志
     *
     * @param transformTaskLogUpdateDto 任务调用日志修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean updateById(TransformTaskLogUpdateDTO transformTaskLogUpdateDto) {
        updateCheck(transformTaskLogUpdateDto);
        TransformTaskLog transformTaskLog = convertUpdateTransformTaskLogModel(transformTaskLogUpdateDto);
        LambdaUpdateWrapper<TransformTaskLog> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(transformTaskLog, lambdaUpdateWrapper);
        return transformTaskLogRepository.update(transformTaskLog, lambdaUpdateWrapper);
    }

    /**
     * 更新检查
     *
     * @param transformTaskLogUpdateDto: 任务调用日志更新对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(TransformTaskLogUpdateDTO transformTaskLogUpdateDto) {

    }

    /**
     * 构建修改条件
     *
     * @param transformTaskLog: 任务调用日志
     * @param updateWrapper:    更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(TransformTaskLog transformTaskLog, LambdaUpdateWrapper<TransformTaskLog> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(TransformTaskLog::getId, transformTaskLog.getId());
    }

    /**
     * 修改模型转换
     *
     * @param transformTaskLogUpdateDto: 任务调用日志更新对象
     * @return TransformTaskLog
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public TransformTaskLog convertUpdateTransformTaskLogModel(TransformTaskLogUpdateDTO transformTaskLogUpdateDto) {
        ArgumentAssert.notNull(transformTaskLogUpdateDto.getId(), "id不能为空");
        return TransformTaskLogConvert.INSTANCE.convertTransformTaskLog(transformTaskLogUpdateDto);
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
    public boolean deleteById(Long id) {
        return transformTaskLogRepository.removeById(id);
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
     * @param transformTaskLogDto 任务调用日志导出DTO
     * @param response            http response
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public void exportData(TransformTaskLogDTO transformTaskLogDto, HttpServletResponse response) {

    }
}

