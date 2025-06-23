package org.apollo.data.gateway.infrastructure.mapper;

import org.apollo.data.gateway.infrastructure.entity.system.SmsRecord;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * <p>
 * 短信消息记录 Mapper 接口
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-23
 */
@Mapper
public interface SmsRecordMapper extends BaseMapper<SmsRecord> {

}
