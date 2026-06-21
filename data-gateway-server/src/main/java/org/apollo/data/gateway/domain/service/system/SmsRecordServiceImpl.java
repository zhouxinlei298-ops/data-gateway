package org.apollo.data.gateway.domain.service.system;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.system.SmsRecordService;
import org.apollo.data.gateway.domain.convert.system.SmsRecordConvert;
import org.apollo.data.gateway.domain.model.dto.system.SmsRecordDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsRecordSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsRecordUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.SmsRecordVO;
import org.apollo.data.gateway.domain.repository.system.SmsRecordRepository;
import org.apollo.data.gateway.infrastructure.entity.system.SmsRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * 短信消息记录 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-23
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SmsRecordServiceImpl implements SmsRecordService {

    private final SmsRecordRepository smsRecordRepository;

    /**
     * 分页条件查询
     *
     * @param smsRecordDto: 短信消息记录DTO对象
     * @param page:         分页入参
     * @return Page<SmsRecordVO>
     * @author zhouxinlei
     * @since 2025-06-23
     */
    @Override
    public Page<SmsRecordVO> page(Page<SmsRecord> page, SmsRecordDTO smsRecordDto) {
        queryPageCheck(smsRecordDto);
        SmsRecord smsRecord = convertPageQuerySmsRecord(smsRecordDto);
        QueryWrapper<SmsRecord> queryWrapper = new QueryWrapper<>(smsRecord);
        buildPageQueryWrapper(smsRecord, queryWrapper);
        Page<SmsRecord> smsRecordPage = smsRecordRepository.page(page, queryWrapper);
        return assignment(convertSmsRecordVoPage(smsRecordPage));
    }

    /**
     * 分页条件检查
     *
     * @param smsRecordDto: 短信消息记录DTO对象
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private void queryPageCheck(SmsRecordDTO smsRecordDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param smsRecordDto: 短信消息记录DTO对象
     * @return SmsRecord
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private SmsRecord convertPageQuerySmsRecord(SmsRecordDTO smsRecordDto) {
        return SmsRecordConvert.INSTANCE.convertSmsRecord(smsRecordDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param smsRecord:    短信消息记录
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private void buildPageQueryWrapper(SmsRecord smsRecord, QueryWrapper<SmsRecord> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param smsRecordVOPage: 分页显示VO
     * @return Page<SmsRecord>
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private Page<SmsRecordVO> assignment(Page<SmsRecordVO> smsRecordVOPage) {
        smsRecordVOPage.getRecords().forEach(smsRecordVO -> {
        });
        return smsRecordVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<SmsRecord>
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private Page<SmsRecordVO> convertSmsRecordVoPage(Page<SmsRecord> page) {
        return SmsRecordConvert.INSTANCE.convertSmsRecordVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param smsRecordDto: 短信消息记录DTO对象
     * @return List<SmsRecordVO>
     * @author zhouxinlei
     * @since 2025-06-23
     */
    @Override
    public List<SmsRecordVO> list(SmsRecordDTO smsRecordDto) {
        queryListCheck(smsRecordDto);
        SmsRecord smsRecord = convertSmsRecordListQuery(smsRecordDto);
        QueryWrapper<SmsRecord> queryWrapper = new QueryWrapper<>(smsRecord);
        buildListQueryWrapper(smsRecord, queryWrapper);
        List<SmsRecord> smsRecordList = smsRecordRepository.list(queryWrapper);
        List<SmsRecordVO> smsRecordVoList = convertSmsRecordVoList(smsRecordList);
        return assignment(smsRecordVoList);
    }

    /**
     * 集合条件检查
     *
     * @param smsRecordDto: 短信消息记录DTO对象
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private void queryListCheck(SmsRecordDTO smsRecordDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param smsRecordDto: 短信消息记录DTO对象
     * @return Page<SmsRecord>
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private SmsRecord convertSmsRecordListQuery(SmsRecordDTO smsRecordDto) {
        return SmsRecordConvert.INSTANCE.convertSmsRecord(smsRecordDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param smsRecord:    短信消息记录
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private void buildListQueryWrapper(SmsRecord smsRecord, QueryWrapper<SmsRecord> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param smsRecordList: 短信消息记录列表
     * @return List<SmsRecordVO>
     * @author zhouxinlei
     * @since 2025-06-23
     */
    public List<SmsRecordVO> convertSmsRecordVoList(List<SmsRecord> smsRecordList) {
        return SmsRecordConvert.INSTANCE.convertSmsRecordVoList(smsRecordList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param smsRecordVoList: 短信消息记录VO列表
     * @return List<SmsRecord>
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private List<SmsRecordVO> assignment(List<SmsRecordVO> smsRecordVoList) {
        smsRecordVoList.forEach(smsRecordVO -> {
        });
        return smsRecordVoList;
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return SmsRecordVO
     * @author zhouxinlei
     * @since 2025-06-23
     */
    @Override
    public SmsRecordVO getById(Long id) {
        SmsRecord smsRecord = smsRecordRepository.getById(id);
        SmsRecordVO smsRecordVo = convertSmsRecordVo(smsRecord);
        return assignment(smsRecordVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param smsRecord: 短信消息记录
     * @return SmsRecordVO
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private SmsRecordVO convertSmsRecordVo(SmsRecord smsRecord) {
        return SmsRecordConvert.INSTANCE.convertSmsRecordVo(smsRecord);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param smsRecordVO: 短信消息记录VO
     * @return SmsRecord
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private SmsRecordVO assignment(SmsRecordVO smsRecordVO) {
        return smsRecordVO;
    }

    /**
     * 新增短信消息记录
     *
     * @param smsRecordSaveDto 短信消息记录新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-23
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(SmsRecordSaveDTO smsRecordSaveDto) {
        saveCheck(smsRecordSaveDto);
        SmsRecord smsRecord = convertSmsRecordSaveModel(smsRecordSaveDto);
        return smsRecordRepository.save(smsRecord);
    }

    /**
     * 保存检查
     *
     * @param smsRecordSaveDto: 短信消息记录保存Dto
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private void saveCheck(SmsRecordSaveDTO smsRecordSaveDto) {

    }

    /**
     * 新增模型转换
     *
     * @param smsRecordSaveDto: 短信消息记录保存Dto
     * @return SmsRecord
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private SmsRecord convertSmsRecordSaveModel(SmsRecordSaveDTO smsRecordSaveDto) {
        return SmsRecordConvert.INSTANCE.convertSmsRecord(smsRecordSaveDto);
    }

    /**
     * 修改短信消息记录
     *
     * @param smsRecordUpdateDto 短信消息记录修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-23
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(SmsRecordUpdateDTO smsRecordUpdateDto) {
        updateCheck(smsRecordUpdateDto);
        SmsRecord smsRecord = convertUpdateSmsRecordModel(smsRecordUpdateDto);
        LambdaUpdateWrapper<SmsRecord> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(smsRecord, lambdaUpdateWrapper);
        return smsRecordRepository.update(smsRecord, lambdaUpdateWrapper);
    }

    /**
     * 更新检查
     *
     * @param smsRecordUpdateDto: 短信消息记录更新对象
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private void updateCheck(SmsRecordUpdateDTO smsRecordUpdateDto) {

    }

    /**
     * 构建修改条件
     *
     * @param smsRecord:     短信消息记录
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private void buildUpdateWrapper(SmsRecord smsRecord, LambdaUpdateWrapper<SmsRecord> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(SmsRecord::getId, smsRecord.getId());
    }

    /**
     * 修改模型转换
     *
     * @param smsRecordUpdateDto: 短信消息记录更新对象
     * @return SmsRecord
     * @author zhouxinlei
     * @since 2025-06-23
     */
    public SmsRecord convertUpdateSmsRecordModel(SmsRecordUpdateDTO smsRecordUpdateDto) {
        ArgumentAssert.notNull(smsRecordUpdateDto.getId(), "id不能为空");
        return SmsRecordConvert.INSTANCE.convertSmsRecord(smsRecordUpdateDto);
    }

    /**
     * 删除
     *
     * @param id: id
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-23
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        return smsRecordRepository.removeById(id);
    }

    /**
     * Excel导入
     *
     * @param multipartFile: 文件
     * @return Integer
     * @author zhouxinlei
     * @since 2025-06-23
     */
    @Override
    public Integer importExcel(MultipartFile multipartFile) {
        return 0;
    }

    /**
     * Excel导出
     *
     * @param smsRecordDto 短信消息记录导出DTO
     * @param response     http response
     * @author zhouxinlei
     * @since 2025-06-23
     */
    @Override
    public void exportData(SmsRecordDTO smsRecordDto, HttpServletResponse response) {

    }
}

