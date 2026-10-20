package org.apollo.data.gateway.application.service.system;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.system.SmsRecordDTO;
import org.apollo.data.gateway.domain.model.vo.system.SmsRecordVO;
import org.apollo.data.gateway.infrastructure.entity.system.SmsRecord;

/**
 * <p>
 * 短信消息记录 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-23
 * @see org.apollo.data.gateway.domain.model.dto.system.SmsRecordDTO
 */
public interface SmsRecordService {

    /**
     * 短信消息记录分页条件查询
     *
     * @param page 分页入参
     * @param smsRecordDto 短信消息记录DTO分页查询对象
     * @return 匹配条件的分页查询结果
     */
    Page<SmsRecordVO> page(Page<SmsRecord> page, SmsRecordDTO smsRecordDto);

    /**
     * 短信消息记录集合条件查询
     *
     * @param smsRecordDto 短信消息记录DTO查询对象
     * @return 匹配条件的记录列表
     */
    List<SmsRecordVO> list(SmsRecordDTO smsRecordDto);

    /**
     * 根据id查询短信消息记录
     *
     * @param id 记录标识
     * @return 短信发送记录详情
     */
    SmsRecordVO getById(Long id);

    /**
     * 导出短信发送记录为 UTF-8 CSV
     *
     * @param smsRecordDto 短信消息记录导出DTO
     * @param response 承载 UTF-8 CSV 下载内容的 Servlet 响应
     */
    void exportData(SmsRecordDTO smsRecordDto, HttpServletResponse response);

}
