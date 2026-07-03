package org.apollo.data.gateway.domain.convert.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelDataDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelDataSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelDataUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiModelDataExportVO;
import org.apollo.data.gateway.domain.model.vo.api.ApiModelDataVO;
import org.apollo.data.gateway.infrastructure.entity.api.ModelData;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * 模型数据 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface ApiModelDataConvert {

    ApiModelDataConvert INSTANCE = Mappers.getMapper(ApiModelDataConvert.class);

    /**
     * apiModelDataDto转换为ApiModelData
     *
     * @param apiModelDataDto 模型数据DTO对象
     * @return ApiModelData
     */
    ModelData convertApiModelData(ApiModelDataDTO apiModelDataDto);

    /**
     * apiModelDataSaveDto转换为ApiModelData
     *
     * @param apiModelDataSaveDto 模型数据保存对象
     * @return ApiModelData
     */
    ModelData convertApiModelData(ApiModelDataSaveDTO apiModelDataSaveDto);

    /**
     * apiModelDataUpdateDto转换为ApiModelData
     *
     * @param apiModelDataUpdateDto 模型数据更新对象
     * @return ApiModelData
     */
    ModelData convertApiModelData(ApiModelDataUpdateDTO apiModelDataUpdateDto);

    /**
     * ApiModelData转换为ApiModelDataVO
     *
     * @param modelData 模型数据DTO对象
     * @return ApiModelDataVO
     */
    ApiModelDataVO convertApiModelDataVo(ModelData modelData);

    /**
     * apiModelData列表转换为ApiModelDataVO列表
     *
     * @param modelDataList 模型数据列表
     * @return List<ApiModelDataVO>
     */
    List<ApiModelDataVO> convertApiModelDataVoList(List<ModelData> modelDataList);

    /**
     * 模型数据分页对象转换为ApiModelDataVO分页对象
     *
     * @param apiModelDataPage 模型数据分页对象
     * @return Page<ApiModelDataVO>
     */
    Page<ApiModelDataVO> convertApiModelDataVoPage(Page<ModelData> apiModelDataPage);

    List<ApiModelDataExportVO> convertApiModelDataExportVoList(List<ModelData> modelDataList);

    List<ModelData> convertApiModelDataList(List<ApiModelDataExportVO> apiModelDataExportList);
}
