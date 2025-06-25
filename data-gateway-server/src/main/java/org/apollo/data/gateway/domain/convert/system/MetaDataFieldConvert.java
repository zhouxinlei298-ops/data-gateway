package org.apollo.data.gateway.domain.convert.system;

import org.apollo.data.gateway.infrastructure.entity.system.MetaDataField;
import org.apollo.data.gateway.domain.model.vo.system.MetaDataFieldVO;
import org.apollo.data.gateway.domain.model.dto.system.MetaDataFieldSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.MetaDataFieldUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.system.MetaDataFieldDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import java.util.List;

/**
 * <p>
 * 元数据字段 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-25
 */
@Mapper
public interface MetaDataFieldConvert {

    MetaDataFieldConvert INSTANCE = Mappers.getMapper(MetaDataFieldConvert.class);

    /**
     * metaDataFieldDto转换为MetaDataField
     *
     * @param metaDataFieldDto 元数据字段DTO对象
     * @return MetaDataField
     */
    MetaDataField convertMetaDataField(MetaDataFieldDTO metaDataFieldDto);

    /**
     * metaDataFieldSaveDto转换为MetaDataField
     *
     * @param metaDataFieldSaveDto 元数据字段保存对象
     * @return MetaDataField
     */
    MetaDataField convertMetaDataField(MetaDataFieldSaveDTO metaDataFieldSaveDto);

    /**
     * metaDataFieldUpdateDto转换为MetaDataField
     *
     * @param metaDataFieldUpdateDto 元数据字段更新对象
     * @return MetaDataField
     */
    MetaDataField convertMetaDataField(MetaDataFieldUpdateDTO metaDataFieldUpdateDto);

    /**
     * MetaDataField转换为MetaDataFieldVO
     *
     * @param metaDataField 元数据字段DTO对象
     * @return MetaDataFieldVO
     */
    MetaDataFieldVO convertMetaDataFieldVo(MetaDataField metaDataField);

    /**
     * metaDataField列表转换为MetaDataFieldVO列表
     *
     * @param metaDataFieldList 元数据字段列表
     * @return List<MetaDataFieldVO>
     */
    List<MetaDataFieldVO> convertMetaDataFieldVoList(List<MetaDataField> metaDataFieldList);

    /**
     * 元数据字段分页对象转换为MetaDataFieldVO分页对象
     *
     * @param metaDataFieldPage 元数据字段分页对象
     * @return Page<MetaDataFieldVO>
     */
    Page<MetaDataFieldVO> convertMetaDataFieldVoPage(Page<MetaDataField> metaDataFieldPage);
}
