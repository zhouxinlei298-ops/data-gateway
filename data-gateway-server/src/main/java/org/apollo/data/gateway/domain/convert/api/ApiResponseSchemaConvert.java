package org.apollo.data.gateway.domain.convert.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseSchemaDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseSchemaSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseSchemaUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiResponseSchemaVO;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseSchema;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * API响应体结构定义 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface ApiResponseSchemaConvert {

    ApiResponseSchemaConvert INSTANCE = Mappers.getMapper(ApiResponseSchemaConvert.class);

    /**
     * apiResponseSchemaDto转换为ApiResponseSchema
     *
     * @param apiResponseSchemaDto API响应体结构定义DTO对象
     * @return ApiResponseSchema
     */
    ApiResponseSchema convertApiResponseSchema(ApiResponseSchemaDTO apiResponseSchemaDto);

    /**
     * apiResponseSchemaSaveDto转换为ApiResponseSchema
     *
     * @param apiResponseSchemaSaveDto API响应体结构定义保存对象
     * @return ApiResponseSchema
     */
    ApiResponseSchema convertApiResponseSchema(ApiResponseSchemaSaveDTO apiResponseSchemaSaveDto);

    /**
     * apiResponseSchemaUpdateDto转换为ApiResponseSchema
     *
     * @param apiResponseSchemaUpdateDto API响应体结构定义更新对象
     * @return ApiResponseSchema
     */
    ApiResponseSchema convertApiResponseSchema(ApiResponseSchemaUpdateDTO apiResponseSchemaUpdateDto);

    /**
     * ApiResponseSchema转换为ApiResponseSchemaVO
     *
     * @param apiResponseSchema API响应体结构定义DTO对象
     * @return ApiResponseSchemaVO
     */
    ApiResponseSchemaVO convertApiResponseSchemaVo(ApiResponseSchema apiResponseSchema);

    /**
     * apiResponseSchema列表转换为ApiResponseSchemaVO列表
     *
     * @param apiResponseSchemaList API响应体结构定义列表
     * @return List<ApiResponseSchemaVO>
     */
    List<ApiResponseSchemaVO> convertApiResponseSchemaVoList(List<ApiResponseSchema> apiResponseSchemaList);

    /**
     * API响应体结构定义分页对象转换为ApiResponseSchemaVO分页对象
     *
     * @param apiResponseSchemaPage API响应体结构定义分页对象
     * @return Page<ApiResponseSchemaVO>
     */
    Page<ApiResponseSchemaVO> convertApiResponseSchemaVoPage(Page<ApiResponseSchema> apiResponseSchemaPage);
}
