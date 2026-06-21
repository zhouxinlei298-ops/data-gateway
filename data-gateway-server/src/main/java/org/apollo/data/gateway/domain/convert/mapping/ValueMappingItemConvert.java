package org.apollo.data.gateway.domain.convert.mapping;

import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingItemSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingItemUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.ValueMappingItemVO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingItemDTO;
import org.apollo.data.gateway.infrastructure.entity.mapping.ValueMappingItem;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 值映射项 转换类
 *
 * @author zhouxinlei
 * @since 2026-05-03
 */
@Mapper
public interface ValueMappingItemConvert {

    ValueMappingItemConvert INSTANCE = Mappers.getMapper(ValueMappingItemConvert.class);

    ValueMappingItem convertEntity(ValueMappingItemDTO dto);

    ValueMappingItemVO convertVo(ValueMappingItem entity);

    List<ValueMappingItemVO> convertVoList(List<ValueMappingItem> entities);

    ValueMappingItem convertEntity(ValueMappingItemSaveDTO dto);

    ValueMappingItem convertEntity(ValueMappingItemUpdateDTO dto);
}
