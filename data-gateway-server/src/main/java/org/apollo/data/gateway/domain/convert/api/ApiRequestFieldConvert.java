package org.apollo.data.gateway.domain.convert.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestFieldDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestFieldSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestFieldUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiRequestFieldVO;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.gateway.common.entity.RequestFieldData;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * API请求字段定义 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface ApiRequestFieldConvert {

    ApiRequestFieldConvert INSTANCE = Mappers.getMapper(ApiRequestFieldConvert.class);

    /**
     * apiRequestFieldDto转换为ApiRequestField
     *
     * @param apiRequestFieldDto API请求字段定义DTO对象
     * @return ApiRequestField
     */
    ApiRequestField convertApiRequestField(ApiRequestFieldDTO apiRequestFieldDto);

    /**
     * apiRequestFieldSaveDto转换为ApiRequestField
     *
     * @param apiRequestFieldSaveDto API请求字段定义保存对象
     * @return ApiRequestField
     */
    ApiRequestField convertApiRequestField(ApiRequestFieldSaveDTO apiRequestFieldSaveDto);

    /**
     * apiRequestFieldUpdateDto转换为ApiRequestField
     *
     * @param apiRequestFieldUpdateDto API请求字段定义更新对象
     * @return ApiRequestField
     */
    ApiRequestField convertApiRequestField(ApiRequestFieldUpdateDTO apiRequestFieldUpdateDto);

    /**
     * ApiRequestField转换为ApiRequestFieldVO
     *
     * @param apiRequestField API请求字段定义DTO对象
     * @return ApiRequestFieldVO
     */
    ApiRequestFieldVO convertApiRequestFieldVo(ApiRequestField apiRequestField);

    /**
     * apiRequestField列表转换为ApiRequestFieldVO列表
     *
     * @param apiRequestFieldList API请求字段定义列表
     * @return List<ApiRequestFieldVO>
     */
    List<ApiRequestFieldVO> convertApiRequestFieldVoList(List<ApiRequestField> apiRequestFieldList);

    /**
     * API请求字段定义分页对象转换为ApiRequestFieldVO分页对象
     *
     * @param apiRequestFieldPage API请求字段定义分页对象
     * @return Page<ApiRequestFieldVO>
     */
    Page<ApiRequestFieldVO> convertApiRequestFieldVoPage(Page<ApiRequestField> apiRequestFieldPage);

    List<ApiRequestField> convertApiRequestFieldList(List<RequestFieldData> requestFieldList);

    List<RequestFieldData> convertRequestFieldDataList(List<ApiRequestField> apiRequestFields);
}
