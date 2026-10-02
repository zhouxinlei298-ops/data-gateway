package org.apollo.data.gateway.domain.convert.mapping;

import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingItemDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingItemSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingItemUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.ValueMappingItemVO;
import org.apollo.data.gateway.infrastructure.entity.mapping.ValueMappingItem;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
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

    /**
     * 值映射项DTO转换为ValueMappingItem
     *
     * @param dto 值映射项查询DTO对象
     * @return ValueMappingItem
     */
    ValueMappingItem convertEntity(ValueMappingItemDTO dto);

    /**
     * ValueMappingItem转换为ValueMappingItemVO
     *
     * @param entity 值映射项实体对象
     * @return ValueMappingItemVO
     */
    ValueMappingItemVO convertVo(ValueMappingItem entity);

    /**
     * ValueMappingItem列表转换为ValueMappingItemVO列表
     *
     * @param entities 值映射项列表
     * @return List<ValueMappingItemVO>
     */
    List<ValueMappingItemVO> convertVoList(List<ValueMappingItem> entities);

    /**
     * 值映射项分页转换为值映射项VO分页
     *
     * @param page 值映射项分页对象
     * @return 值映射项VO分页对象
     */
    Page<ValueMappingItemVO> convertValueMappingItemVoPage(Page<ValueMappingItem> page);

    /**
     * 值映射项保存对象转换为ValueMappingItem
     *
     * @param dto 值映射项保存对象
     * @return ValueMappingItem
     */
    ValueMappingItem convertEntity(ValueMappingItemSaveDTO dto);

    /**
     * 值映射项更新对象转换为ValueMappingItem
     *
     * @param dto 值映射项更新对象
     * @return ValueMappingItem
     */
    ValueMappingItem convertEntity(ValueMappingItemUpdateDTO dto);
}
