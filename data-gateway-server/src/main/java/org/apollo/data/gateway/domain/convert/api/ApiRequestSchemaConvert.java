package org.apollo.data.gateway.domain.convert.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestSchemaDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestSchemaSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestSchemaUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiRequestSchemaVO;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestSchema;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * API请求体结构定义 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface ApiRequestSchemaConvert {

    ApiRequestSchemaConvert INSTANCE = Mappers.getMapper(ApiRequestSchemaConvert.class);

    /**
     * apiRequestSchemaDto转换为ApiRequestSchema
     *
     * @param apiRequestSchemaDto API请求体结构定义DTO对象
     * @return ApiRequestSchema
     */
    ApiRequestSchema convertApiRequestSchema(ApiRequestSchemaDTO apiRequestSchemaDto);

    /**
     * apiRequestSchemaSaveDto转换为ApiRequestSchema
     *
     * @param apiRequestSchemaSaveDto API请求体结构定义保存对象
     * @return ApiRequestSchema
     */
    ApiRequestSchema convertApiRequestSchema(ApiRequestSchemaSaveDTO apiRequestSchemaSaveDto);

    /**
     * apiRequestSchemaUpdateDto转换为ApiRequestSchema
     *
     * @param apiRequestSchemaUpdateDto API请求体结构定义更新对象
     * @return ApiRequestSchema
     */
    ApiRequestSchema convertApiRequestSchema(ApiRequestSchemaUpdateDTO apiRequestSchemaUpdateDto);

    /**
     * ApiRequestSchema转换为ApiRequestSchemaVO
     *
     * @param apiRequestSchema API请求体结构定义DTO对象
     * @return ApiRequestSchemaVO
     */
    ApiRequestSchemaVO convertApiRequestSchemaVo(ApiRequestSchema apiRequestSchema);

    /**
     * apiRequestSchema列表转换为ApiRequestSchemaVO列表
     *
     * @param apiRequestSchemaList API请求体结构定义列表
     * @return List<ApiRequestSchemaVO>
     */
    List<ApiRequestSchemaVO> convertApiRequestSchemaVoList(List<ApiRequestSchema> apiRequestSchemaList);

    /**
     * API请求体结构定义分页对象转换为ApiRequestSchemaVO分页对象
     *
     * @param apiRequestSchemaPage API请求体结构定义分页对象
     * @return Page<ApiRequestSchemaVO>
     */
    Page<ApiRequestSchemaVO> convertApiRequestSchemaVoPage(Page<ApiRequestSchema> apiRequestSchemaPage);
}
