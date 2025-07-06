package org.apollo.data.gateway.domain.service.task;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.application.service.task.TransformTaskInstanceService;
import org.apollo.data.gateway.domain.convert.task.TransformTaskInstanceConvert;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskInstanceDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskInstanceSaveDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskInstanceUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskInstanceVO;
import org.apollo.data.gateway.domain.repository.task.TransformTaskInstanceRepository;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskInstance;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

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
        TransformTaskInstance transformTaskInstance = convertPageQueryTransformTaskInstance(transformTaskInstanceDto);
        QueryWrapper<TransformTaskInstance> queryWrapper = new QueryWrapper<>();
        buildPageQueryWrapper(transformTaskInstance, queryWrapper);
        queryWrapper.lambda().eq(StringUtils.isNotEmpty(transformTaskInstanceDto.getTaskId()),TransformTaskInstance::getTaskId, transformTaskInstanceDto.getTaskId());
        queryWrapper.lambda().like(StringUtils.isNotEmpty(transformTaskInstanceDto.getSourceDecryptData()), TransformTaskInstance::getSourceDecryptData, transformTaskInstanceDto.getSourceDecryptData());
        queryWrapper.lambda().like(StringUtils.isNotEmpty(transformTaskInstanceDto.getRequestUrl()), TransformTaskInstance::getRequestUrl, transformTaskInstanceDto.getRequestUrl());
        queryWrapper.lambda().like(ObjectUtils.isNotEmpty(transformTaskInstanceDto.getStatus()), TransformTaskInstance::getStatus, transformTaskInstanceDto.getStatus());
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
        return TransformTaskInstanceConvert.INSTANCE.convertTransformTaskInstance(transformTaskInstanceDto);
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
        TransformTaskInstance transformTaskInstance = convertTransformTaskInstanceListQuery(transformTaskInstanceDto);
        QueryWrapper<TransformTaskInstance> queryWrapper = new QueryWrapper<>(transformTaskInstance);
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
        return TransformTaskInstanceConvert.INSTANCE.convertTransformTaskInstance(transformTaskInstanceDto);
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
    public TransformTaskInstanceVO getById(Long id) {
        TransformTaskInstance transformTaskInstance = transformTaskInstanceRepository.getById(id);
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
        return transformTaskInstanceRepository.removeById(id);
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

