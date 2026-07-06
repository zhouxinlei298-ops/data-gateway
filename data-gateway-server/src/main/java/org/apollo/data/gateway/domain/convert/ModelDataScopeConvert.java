package org.apollo.data.gateway.domain.convert;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.api.ModelDataScopeDTO;
import org.apollo.data.gateway.domain.model.dto.api.ModelDataScopeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ModelDataScopeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ModelDataScopeVO;
import org.apollo.data.gateway.infrastructure.entity.api.ModelDataScope;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * 模型数据租户范围 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-07-03 09:20:31
 */
@Mapper
public interface ModelDataScopeConvert {

    ModelDataScopeConvert INSTANCE = Mappers.getMapper(ModelDataScopeConvert.class);

    /**
     * modelDataScopeDto转换为ModelDataScope
     *
     * @param modelDataScopeDto 模型数据租户范围DTO对象
     * @return ModelDataScope
     */
    ModelDataScope convertModelDataScope(ModelDataScopeDTO modelDataScopeDto);

    /**
     * modelDataScopeSaveDto转换为ModelDataScope
     *
     * @param modelDataScopeSaveDto 模型数据租户范围保存对象
     * @return ModelDataScope
     */
    ModelDataScope convertModelDataScope(ModelDataScopeSaveDTO modelDataScopeSaveDto);

    /**
     * modelDataScopeUpdateDto转换为ModelDataScope
     *
     * @param modelDataScopeUpdateDto 模型数据租户范围更新对象
     * @return ModelDataScope
     */
    ModelDataScope convertModelDataScope(ModelDataScopeUpdateDTO modelDataScopeUpdateDto);

    /**
     * ModelDataScope转换为ModelDataScopeVO
     *
     * @param modelDataScope 模型数据租户范围DTO对象
     * @return ModelDataScopeVO
     */
    ModelDataScopeVO convertModelDataScopeVo(ModelDataScope modelDataScope);

    /**
     * modelDataScope列表转换为ModelDataScopeVO列表
     *
     * @param modelDataScopeList 模型数据租户范围列表
     * @return List<ModelDataScopeVO>
     */
    List<ModelDataScopeVO> convertModelDataScopeVoList(List<ModelDataScope> modelDataScopeList);

    /**
     * 模型数据租户范围分页对象转换为ModelDataScopeVO分页对象
     *
     * @param modelDataScopePage 模型数据租户范围分页对象
     * @return Page<ModelDataScopeVO>
     */
    Page<ModelDataScopeVO> convertModelDataScopeVoPage(Page<ModelDataScope> modelDataScopePage);
}
