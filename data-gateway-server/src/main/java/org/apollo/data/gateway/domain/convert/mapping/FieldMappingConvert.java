package org.apollo.data.gateway.domain.convert.mapping;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.mapping.FieldMappingDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.FieldMappingSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.FieldMappingUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.FieldMappingVO;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * 字段映射关系表 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface FieldMappingConvert {

    FieldMappingConvert INSTANCE = Mappers.getMapper(FieldMappingConvert.class);

    /**
     * fieldMappingDto转换为FieldMapping
     *
     * @param fieldMappingDto 字段映射关系表DTO对象
     * @return FieldMapping
     */
    FieldMapping convertFieldMapping(FieldMappingDTO fieldMappingDto);

    /**
     * fieldMappingSaveDto转换为FieldMapping
     *
     * @param fieldMappingSaveDto 字段映射关系表保存对象
     * @return FieldMapping
     */
    FieldMapping convertFieldMapping(FieldMappingSaveDTO fieldMappingSaveDto);

    /**
     * fieldMappingUpdateDto转换为FieldMapping
     *
     * @param fieldMappingUpdateDto 字段映射关系表更新对象
     * @return FieldMapping
     */
    FieldMapping convertFieldMapping(FieldMappingUpdateDTO fieldMappingUpdateDto);

    /**
     * FieldMapping转换为FieldMappingVO
     *
     * @param fieldMapping 字段映射关系表DTO对象
     * @return FieldMappingVO
     */
    FieldMappingVO convertFieldMappingVo(FieldMapping fieldMapping);

    /**
     * fieldMapping列表转换为FieldMappingVO列表
     *
     * @param fieldMappingList 字段映射关系表列表
     * @return List<FieldMappingVO>
     */
    List<FieldMappingVO> convertFieldMappingVoList(List<FieldMapping> fieldMappingList);

    /**
     * 字段映射关系表分页对象转换为FieldMappingVO分页对象
     *
     * @param fieldMappingPage 字段映射关系表分页对象
     * @return Page<FieldMappingVO>
     */
    Page<FieldMappingVO> convertFieldMappingVoPage(Page<FieldMapping> fieldMappingPage);
}
