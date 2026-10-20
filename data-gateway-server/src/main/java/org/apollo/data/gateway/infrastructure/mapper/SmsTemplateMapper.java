package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.system.SmsTemplate;

/**
 * <p>
 * 短信模板配置 Mapper 接口
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 11:46:37
 * @see BaseMapper
 */
@Mapper
public interface SmsTemplateMapper extends BaseMapper<SmsTemplate> {

}
