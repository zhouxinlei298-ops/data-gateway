package org.apollo.data.gateway.domain.convert.mapping;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.mapping.DataMappingDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.DataMappingSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.DataMappingUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.DataMappingVO;
import org.apollo.data.gateway.infrastructure.entity.mapping.DataMapping;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * 数据映射规则 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface DataMappingConvert {

    DataMappingConvert INSTANCE = Mappers.getMapper(DataMappingConvert.class);

    /**
     * dataMappingDto转换为DataMapping
     *
     * @param dataMappingDto 数据映射规则DTO对象
     * @return DataMapping
     */
    DataMapping convertDataMapping(DataMappingDTO dataMappingDto);

    /**
     * dataMappingSaveDto转换为DataMapping
     *
     * @param dataMappingSaveDto 数据映射规则保存对象
     * @return DataMapping
     */
    DataMapping convertDataMapping(DataMappingSaveDTO dataMappingSaveDto);

    /**
     * dataMappingUpdateDto转换为DataMapping
     *
     * @param dataMappingUpdateDto 数据映射规则更新对象
     * @return DataMapping
     */
    DataMapping convertDataMapping(DataMappingUpdateDTO dataMappingUpdateDto);

    /**
     * DataMapping转换为DataMappingVO
     *
     * @param dataMapping 数据映射规则DTO对象
     * @return DataMappingVO
     */
    DataMappingVO convertDataMappingVo(DataMapping dataMapping);

    /**
     * dataMapping列表转换为DataMappingVO列表
     *
     * @param dataMappingList 数据映射规则列表
     * @return List<DataMappingVO>
     */
    List<DataMappingVO> convertDataMappingVoList(List<DataMapping> dataMappingList);

    /**
     * 数据映射规则分页对象转换为DataMappingVO分页对象
     *
     * @param dataMappingPage 数据映射规则分页对象
     * @return Page<DataMappingVO>
     */
    Page<DataMappingVO> convertDataMappingVoPage(Page<DataMapping> dataMappingPage);
}
