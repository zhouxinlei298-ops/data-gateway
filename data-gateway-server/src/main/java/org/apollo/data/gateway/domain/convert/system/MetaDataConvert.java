package org.apollo.data.gateway.domain.convert.system;

import org.apollo.data.gateway.infrastructure.entity.system.MetaData;
import org.apollo.data.gateway.domain.model.vo.system.MetaDataVO;
import org.apollo.data.gateway.domain.model.dto.system.MetaDataSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.MetaDataUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.system.MetaDataDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import java.util.List;

/**
 * <p>
 * 元数据 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-25
 */
@Mapper
public interface MetaDataConvert {

    MetaDataConvert INSTANCE = Mappers.getMapper(MetaDataConvert.class);

    /**
     * metaDataDto转换为MetaData
     *
     * @param metaDataDto 元数据DTO对象
     * @return MetaData
     */
    MetaData convertMetaData(MetaDataDTO metaDataDto);

    /**
     * metaDataSaveDto转换为MetaData
     *
     * @param metaDataSaveDto 元数据保存对象
     * @return MetaData
     */
    MetaData convertMetaData(MetaDataSaveDTO metaDataSaveDto);

    /**
     * metaDataUpdateDto转换为MetaData
     *
     * @param metaDataUpdateDto 元数据更新对象
     * @return MetaData
     */
    MetaData convertMetaData(MetaDataUpdateDTO metaDataUpdateDto);

    /**
     * MetaData转换为MetaDataVO
     *
     * @param metaData 元数据DTO对象
     * @return MetaDataVO
     */
    MetaDataVO convertMetaDataVo(MetaData metaData);

    /**
     * metaData列表转换为MetaDataVO列表
     *
     * @param metaDataList 元数据列表
     * @return List<MetaDataVO>
     */
    List<MetaDataVO> convertMetaDataVoList(List<MetaData> metaDataList);

    /**
     * 元数据分页对象转换为MetaDataVO分页对象
     *
     * @param metaDataPage 元数据分页对象
     * @return Page<MetaDataVO>
     */
    Page<MetaDataVO> convertMetaDataVoPage(Page<MetaData> metaDataPage);
}
