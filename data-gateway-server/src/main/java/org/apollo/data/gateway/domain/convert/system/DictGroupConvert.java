package org.apollo.data.gateway.domain.convert.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.system.DictGroupDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictGroupSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictGroupUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.DictGroupVO;
import org.apollo.data.gateway.infrastructure.entity.system.DictGroup;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * 字典类型分组 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface DictGroupConvert {

    DictGroupConvert INSTANCE = Mappers.getMapper(DictGroupConvert.class);

    /**
     * dictGroupDto转换为DictGroup
     *
     * @param dictGroupDto 字典类型分组DTO对象
     * @return DictGroup
     */
    DictGroup convertDictGroup(DictGroupDTO dictGroupDto);

    /**
     * dictGroupSaveDto转换为DictGroup
     *
     * @param dictGroupSaveDto 字典类型分组保存对象
     * @return DictGroup
     */
    DictGroup convertDictGroup(DictGroupSaveDTO dictGroupSaveDto);

    /**
     * dictGroupUpdateDto转换为DictGroup
     *
     * @param dictGroupUpdateDto 字典类型分组更新对象
     * @return DictGroup
     */
    DictGroup convertDictGroup(DictGroupUpdateDTO dictGroupUpdateDto);

    /**
     * DictGroup转换为DictGroupVO
     *
     * @param dictGroup 字典类型分组DTO对象
     * @return DictGroupVO
     */
    DictGroupVO convertDictGroupVo(DictGroup dictGroup);

    /**
     * dictGroup列表转换为DictGroupVO列表
     *
     * @param dictGroupList 字典类型分组列表
     * @return List<DictGroupVO>
     */
    List<DictGroupVO> convertDictGroupVoList(List<DictGroup> dictGroupList);

    /**
     * 字典类型分组分页对象转换为DictGroupVO分页对象
     *
     * @param dictGroupPage 字典类型分组分页对象
     * @return Page<DictGroupVO>
     */
    Page<DictGroupVO> convertDictGroupVoPage(Page<DictGroup> dictGroupPage);
}
