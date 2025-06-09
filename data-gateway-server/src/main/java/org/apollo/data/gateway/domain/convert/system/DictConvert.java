package org.apollo.data.gateway.domain.convert.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.system.DictDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.DictVO;
import org.apollo.data.gateway.infrastructure.entity.system.Dict;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * 数据词典 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface DictConvert {

    DictConvert INSTANCE = Mappers.getMapper(DictConvert.class);

    /**
     * dictDto转换为Dict
     *
     * @param dictDto 数据词典DTO对象
     * @return Dict
     */
    Dict convertDict(DictDTO dictDto);

    /**
     * dictSaveDto转换为Dict
     *
     * @param dictSaveDto 数据词典保存对象
     * @return Dict
     */
    Dict convertDict(DictSaveDTO dictSaveDto);

    /**
     * dictUpdateDto转换为Dict
     *
     * @param dictUpdateDto 数据词典更新对象
     * @return Dict
     */
    Dict convertDict(DictUpdateDTO dictUpdateDto);

    /**
     * Dict转换为DictVO
     *
     * @param dict 数据词典DTO对象
     * @return DictVO
     */
    DictVO convertDictVo(Dict dict);

    /**
     * dict列表转换为DictVO列表
     *
     * @param dictList 数据词典列表
     * @return List<DictVO>
     */
    List<DictVO> convertDictVoList(List<Dict> dictList);

    /**
     * 数据词典分页对象转换为DictVO分页对象
     *
     * @param dictPage 数据词典分页对象
     * @return Page<DictVO>
     */
    Page<DictVO> convertDictVoPage(Page<Dict> dictPage);
}
