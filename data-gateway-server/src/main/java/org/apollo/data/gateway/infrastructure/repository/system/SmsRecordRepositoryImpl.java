package org.apollo.data.gateway.infrastructure.repository.system;

import org.apollo.data.gateway.infrastructure.entity.system.SmsRecord;
import org.apollo.data.gateway.infrastructure.mapper.SmsRecordMapper;
import org.apollo.data.gateway.domain.repository.system.SmsRecordRepository;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 短信消息记录 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-23
 */
@Repository
public class SmsRecordRepositoryImpl extends ServiceImpl<SmsRecordMapper, SmsRecord> implements SmsRecordRepository {

}
