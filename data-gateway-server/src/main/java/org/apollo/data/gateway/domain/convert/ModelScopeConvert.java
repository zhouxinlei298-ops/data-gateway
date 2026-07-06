package org.apollo.data.gateway.domain.convert;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.api.ModelScopeDTO;
import org.apollo.data.gateway.domain.model.dto.api.ModelScopeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ModelScopeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ModelScopeVO;
import org.apollo.data.gateway.infrastructure.entity.api.ModelScope;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * 模型租户范围 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-07-03 09:20:31
 */
@Mapper
public interface ModelScopeConvert {

    ModelScopeConvert INSTANCE = Mappers.getMapper(ModelScopeConvert.class);

    /**
     * modelScopeDto转换为ModelScope
     *
     * @param modelScopeDto 模型租户范围DTO对象
     * @return ModelScope
     */
    ModelScope convertModelScope(ModelScopeDTO modelScopeDto);

    /**
     * modelScopeSaveDto转换为ModelScope
     *
     * @param modelScopeSaveDto 模型租户范围保存对象
     * @return ModelScope
     */
    ModelScope convertModelScope(ModelScopeSaveDTO modelScopeSaveDto);

    /**
     * modelScopeUpdateDto转换为ModelScope
     *
     * @param modelScopeUpdateDto 模型租户范围更新对象
     * @return ModelScope
     */
    ModelScope convertModelScope(ModelScopeUpdateDTO modelScopeUpdateDto);

    /**
     * ModelScope转换为ModelScopeVO
     *
     * @param modelScope 模型租户范围DTO对象
     * @return ModelScopeVO
     */
    ModelScopeVO convertModelScopeVo(ModelScope modelScope);

    /**
     * modelScope列表转换为ModelScopeVO列表
     *
     * @param modelScopeList 模型租户范围列表
     * @return List<ModelScopeVO>
     */
    List<ModelScopeVO> convertModelScopeVoList(List<ModelScope> modelScopeList);

    /**
     * 模型租户范围分页对象转换为ModelScopeVO分页对象
     *
     * @param modelScopePage 模型租户范围分页对象
     * @return Page<ModelScopeVO>
     */
    Page<ModelScopeVO> convertModelScopeVoPage(Page<ModelScope> modelScopePage);
}
