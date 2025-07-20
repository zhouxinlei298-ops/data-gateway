package org.apollo.data.gateway.domain.convert.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseFieldDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseFieldSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseFieldUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiResponseFieldVO;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
import org.apollo.gateway.common.entity.ResponseFieldData;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * API响应字段定义 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface ApiResponseFieldConvert {

    ApiResponseFieldConvert INSTANCE = Mappers.getMapper(ApiResponseFieldConvert.class);

    /**
     * apiResponseFieldDto转换为ApiResponseField
     *
     * @param apiResponseFieldDto API响应字段定义DTO对象
     * @return ApiResponseField
     */
    ApiResponseField convertApiResponseField(ApiResponseFieldDTO apiResponseFieldDto);

    /**
     * apiResponseFieldSaveDto转换为ApiResponseField
     *
     * @param apiResponseFieldSaveDto API响应字段定义保存对象
     * @return ApiResponseField
     */
    ApiResponseField convertApiResponseField(ApiResponseFieldSaveDTO apiResponseFieldSaveDto);

    /**
     * apiResponseFieldUpdateDto转换为ApiResponseField
     *
     * @param apiResponseFieldUpdateDto API响应字段定义更新对象
     * @return ApiResponseField
     */
    ApiResponseField convertApiResponseField(ApiResponseFieldUpdateDTO apiResponseFieldUpdateDto);

    /**
     * ApiResponseField转换为ApiResponseFieldVO
     *
     * @param apiResponseField API响应字段定义DTO对象
     * @return ApiResponseFieldVO
     */
    ApiResponseFieldVO convertApiResponseFieldVo(ApiResponseField apiResponseField);

    /**
     * apiResponseField列表转换为ApiResponseFieldVO列表
     *
     * @param apiResponseFieldList API响应字段定义列表
     * @return List<ApiResponseFieldVO>
     */
    List<ApiResponseFieldVO> convertApiResponseFieldVoList(List<ApiResponseField> apiResponseFieldList);

    /**
     * API响应字段定义分页对象转换为ApiResponseFieldVO分页对象
     *
     * @param apiResponseFieldPage API响应字段定义分页对象
     * @return Page<ApiResponseFieldVO>
     */
    Page<ApiResponseFieldVO> convertApiResponseFieldVoPage(Page<ApiResponseField> apiResponseFieldPage);

    List<ApiResponseField> convertApiResponseFieldList(List<ResponseFieldData> responseFieldDataList);

    List<ResponseFieldData> convertResponseFieldDataList(List<ApiResponseField> apiResponseFields);
}
