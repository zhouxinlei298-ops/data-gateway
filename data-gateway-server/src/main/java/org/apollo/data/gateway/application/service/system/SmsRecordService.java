package org.apollo.data.gateway.application.service.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletResponse;
import org.apollo.data.gateway.domain.model.dto.system.SmsRecordDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsRecordSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsRecordUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.SmsRecordVO;
import org.apollo.data.gateway.infrastructure.entity.system.SmsRecord;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * 短信消息记录 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-23
 */
public interface SmsRecordService {


    /**
     * 短信消息记录分页条件查询
     *
     * @param page          分页入参
     * @param smsRecordDto: 短信消息记录DTO分页查询对象
     * @return Page<SmsRecordVO>
     */
    Page<SmsRecordVO> page(Page<SmsRecord> page, SmsRecordDTO smsRecordDto);


    /**
     * 短信消息记录集合条件查询
     *
     * @param smsRecordDto: 短信消息记录DTO查询对象
     * @return List<SmsRecordVO>
     */
    List<SmsRecordVO> list(SmsRecordDTO smsRecordDto);


    /**
     * 根据id查询短信消息记录
     *
     * @param id id
     * @return SmsRecordVO
     */
    SmsRecordVO getById(Long id);

    /**
     * 新增短信消息记录
     *
     * @param smsRecordSaveDto 短信消息记录新增DTO
     * @return boolean
     */
    boolean save(SmsRecordSaveDTO smsRecordSaveDto);


    /**
     * 修改短信消息记录
     *
     * @param smsRecordUpdateDto 短信消息记录修改DTO
     * @return boolean
     */
    boolean updateById(SmsRecordUpdateDTO smsRecordUpdateDto);


    /**
     * 根据id删除短信消息记录
     *
     * @param id id
     * @return boolean
     */
    boolean deleteById(Long id);


    /**
     * Excel导入
     *
     * @param multipartFile 文件
     * @return Integer
     */
    Integer importExcel(MultipartFile multipartFile);


    /**
     * Excel导出
     *
     * @param smsRecordDto 短信消息记录导出DTO
     * @param response     http response
     */
    void exportData(SmsRecordDTO smsRecordDto, HttpServletResponse response);
}
