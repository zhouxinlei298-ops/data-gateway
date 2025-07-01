package org.apollo.data.gateway.domain.service.task;

import cn.hutool.core.io.IoUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.compress.utils.Lists;
import org.apache.http.entity.ContentType;
import org.apollo.data.gateway.application.service.task.TransformTaskService;
import org.apollo.data.gateway.domain.convert.task.TransformTaskConvert;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskSaveDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskExportVO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskVO;
import org.apollo.data.gateway.domain.repository.mapping.DataMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.mapping.DataMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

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
     * @param transformTaskVOPage: 分页显示VO
     * @return Page<TransformTask>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<TransformTaskVO> assignment(Page<TransformTaskVO> transformTaskVOPage) {
        transformTaskVOPage.getRecords().forEach(transformTaskVO -> {
        });
        return transformTaskVOPage;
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
        transformTaskVoList.forEach(transformTaskVO -> {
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
     * @param transformTaskVO: 数据转换任务表VO
     * @return TransformTask
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private TransformTaskVO assignment(TransformTaskVO transformTaskVO) {
        return transformTaskVO;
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
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean save(TransformTaskSaveDTO transformTaskSaveDto) {
        saveCheck(transformTaskSaveDto);
        TransformTask transformTask = convertTransformTaskSaveModel(transformTaskSaveDto);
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
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean updateById(TransformTaskUpdateDTO transformTaskUpdateDto) {
        updateCheck(transformTaskUpdateDto);
        TransformTask transformTask = convertUpdateTransformTaskModel(transformTaskUpdateDto);
        LambdaUpdateWrapper<TransformTask> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(transformTask, lambdaUpdateWrapper);
        return transformTaskRepository.update(transformTask, lambdaUpdateWrapper);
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
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        return transformTaskRepository.removeById(id);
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
            String filename = "transform-task-".concat(System.currentTimeMillis() + ".json");
            response.setHeader("Content-disposition", "attachment;filename=" + URLEncoder.encode(filename, StandardCharsets.UTF_8.name()));
            outputStream = response.getOutputStream();
            int length;
            byte[] bs = new byte[1024];
            while ((length = inputStream.read(bs)) != -1) {
                outputStream.write(bs, 0, length);
            }
        } catch (IOException e) {
            log.error("导出菜单JSON失败：{}", e.getMessage());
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

