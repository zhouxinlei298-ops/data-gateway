package org.apollo.data.gateway.infrastructure.mapper;

import org.apollo.data.gateway.infrastructure.entity.system.MetaDataField;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * <p>
 * 元数据字段 Mapper 接口
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-25
 */
@Mapper
public interface MetaDataFieldMapper extends BaseMapper<MetaDataField> {

}
