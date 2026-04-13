package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.system.Dict;
import com.github.sparkzxl.mybatis.base.mapper.SuperMapper;

/**
 * <p>
 * 数据词典 Mapper 接口
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface DictMapper extends SuperMapper<Dict> {

}
