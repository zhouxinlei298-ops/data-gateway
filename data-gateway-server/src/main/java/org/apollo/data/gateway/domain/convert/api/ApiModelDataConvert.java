package org.apollo.data.gateway.domain.convert.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelDataDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelDataSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelDataUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiModelDataExportVO;
import org.apollo.data.gateway.domain.model.vo.api.ApiModelDataVO;
import org.apollo.data.gateway.infrastructure.entity.api.ApiModelData;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * API模型数据 转换类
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
     * @param apiModelDataDto API模型数据DTO对象
     * @return ApiModelData
     */
    ApiModelData convertApiModelData(ApiModelDataDTO apiModelDataDto);

    /**
     * apiModelDataSaveDto转换为ApiModelData
     *
     * @param apiModelDataSaveDto API模型数据保存对象
     * @return ApiModelData
     */
    ApiModelData convertApiModelData(ApiModelDataSaveDTO apiModelDataSaveDto);

    /**
     * apiModelDataUpdateDto转换为ApiModelData
     *
     * @param apiModelDataUpdateDto API模型数据更新对象
     * @return ApiModelData
     */
    ApiModelData convertApiModelData(ApiModelDataUpdateDTO apiModelDataUpdateDto);

    /**
     * ApiModelData转换为ApiModelDataVO
     *
     * @param apiModelData API模型数据DTO对象
     * @return ApiModelDataVO
     */
    ApiModelDataVO convertApiModelDataVo(ApiModelData apiModelData);

    /**
     * apiModelData列表转换为ApiModelDataVO列表
     *
     * @param apiModelDataList API模型数据列表
     * @return List<ApiModelDataVO>
     */
    List<ApiModelDataVO> convertApiModelDataVoList(List<ApiModelData> apiModelDataList);

    /**
     * API模型数据分页对象转换为ApiModelDataVO分页对象
     *
     * @param apiModelDataPage API模型数据分页对象
     * @return Page<ApiModelDataVO>
     */
    Page<ApiModelDataVO> convertApiModelDataVoPage(Page<ApiModelData> apiModelDataPage);

    List<ApiModelDataExportVO> convertApiModelDataExportVoList(List<ApiModelData> apiModelDataList);

    List<ApiModelData> convertApiModelDataList(List<ApiModelDataExportVO> apiModelDataExportList);
}
