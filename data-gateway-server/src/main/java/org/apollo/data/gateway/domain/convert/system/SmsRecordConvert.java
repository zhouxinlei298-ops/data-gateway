package org.apollo.data.gateway.domain.convert.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.system.SmsRecordDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsRecordSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsRecordUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.SmsRecordVO;
import org.apollo.data.gateway.infrastructure.entity.system.SmsRecord;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * 短信消息记录 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-23
 */
@Mapper
public interface SmsRecordConvert {

    SmsRecordConvert INSTANCE = Mappers.getMapper(SmsRecordConvert.class);

    /**
     * smsRecordDto转换为SmsRecord
     *
     * @param smsRecordDto 短信消息记录DTO对象
     * @return SmsRecord
     */
    SmsRecord convertSmsRecord(SmsRecordDTO smsRecordDto);

    /**
     * smsRecordSaveDto转换为SmsRecord
     *
     * @param smsRecordSaveDto 短信消息记录保存对象
     * @return SmsRecord
     */
    SmsRecord convertSmsRecord(SmsRecordSaveDTO smsRecordSaveDto);

    /**
     * smsRecordUpdateDto转换为SmsRecord
     *
     * @param smsRecordUpdateDto 短信消息记录更新对象
     * @return SmsRecord
     */
    SmsRecord convertSmsRecord(SmsRecordUpdateDTO smsRecordUpdateDto);

    /**
     * SmsRecord转换为SmsRecordVO
     *
     * @param smsRecord 短信消息记录DTO对象
     * @return SmsRecordVO
     */
    SmsRecordVO convertSmsRecordVo(SmsRecord smsRecord);

    /**
     * smsRecord列表转换为SmsRecordVO列表
     *
     * @param smsRecordList 短信消息记录列表
     * @return List<SmsRecordVO>
     */
    List<SmsRecordVO> convertSmsRecordVoList(List<SmsRecord> smsRecordList);

    /**
     * 短信消息记录分页对象转换为SmsRecordVO分页对象
     *
     * @param smsRecordPage 短信消息记录分页对象
     * @return Page<SmsRecordVO>
     */
    Page<SmsRecordVO> convertSmsRecordVoPage(Page<SmsRecord> smsRecordPage);
}
