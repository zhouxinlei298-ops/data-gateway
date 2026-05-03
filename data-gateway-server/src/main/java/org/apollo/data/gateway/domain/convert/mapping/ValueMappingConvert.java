package org.apollo.data.gateway.domain.convert.mapping;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.ValueMappingVO;
import org.apollo.data.gateway.infrastructure.entity.mapping.ValueMapping;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 值映射规则组 转换类
 *
 * @author zhouxinlei
 * @since 2026-05-03
 */
@Mapper
public interface ValueMappingConvert {

    ValueMappingConvert INSTANCE = Mappers.getMapper(ValueMappingConvert.class);

    ValueMapping convertValueMapping(ValueMappingDTO dto);

    ValueMapping convertValueMapping(ValueMappingSaveDTO dto);

    ValueMapping convertValueMapping(ValueMappingUpdateDTO dto);

    ValueMappingVO convertValueMappingVo(ValueMapping entity);

    List<ValueMappingVO> convertValueMappingVoList(List<ValueMapping> entities);

    Page<ValueMappingVO> convertValueMappingVoPage(Page<ValueMapping> page);
}
