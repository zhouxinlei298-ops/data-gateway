package org.apollo.data.gateway.domain.convert.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelInfoDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiModelExportVO;
import org.apollo.data.gateway.domain.model.vo.api.ApiModelInfoVO;
import org.apollo.data.gateway.infrastructure.entity.api.Model;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * 模型 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface ApiModelConvert {

    ApiModelConvert INSTANCE = Mappers.getMapper(ApiModelConvert.class);

    /**
     * apiModelDto转换为ApiModel
     *
     * @param apiModelInfoDto 模型DTO对象
     * @return ApiModel
     */
    Model convertApiModel(ApiModelInfoDTO apiModelInfoDto);

    /**
     * apiModelSaveDto转换为ApiModel
     *
     * @param apiModelSaveDto 模型保存对象
     * @return ApiModel
     */
    Model convertApiModel(ApiModelSaveDTO apiModelSaveDto);

    /**
     * apiModelUpdateDto转换为ApiModel
     *
     * @param apiModelUpdateDto 模型更新对象
     * @return ApiModel
     */
    Model convertApiModel(ApiModelUpdateDTO apiModelUpdateDto);


    /**
     * apiModelExportVo转换为ApiModelInfo
     *
     * @param apiModelExportVo 模型导出VO对象
     * @return ApiModel
     */
    Model convertApiModel(ApiModelExportVO apiModelExportVo);

    /**
     * ApiModel转换为ApiModelVO
     *
     * @param model 模型DTO对象
     * @return ApiModelVO
     */
    ApiModelInfoVO convertApiModelVo(Model model);

    /**
     * apiModel列表转换为ApiModelVO列表
     *
     * @param modelList 模型列表
     * @return List<ApiModelVO>
     */
    List<ApiModelInfoVO> convertApiModelVoList(List<Model> modelList);

    /**
     * 模型分页对象转换为ApiModelVO分页对象
     *
     * @param apiModelPage 模型分页对象
     * @return Page<ApiModelVO>
     */
    Page<ApiModelInfoVO> convertApiModelVoPage(Page<Model> apiModelPage);

    List<ApiModelExportVO> convertApiModelExportVoList(List<Model> modelList);
}
