package org.apollo.data.gateway.domain.convert.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.api.ApiDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiVO;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.gateway.common.entity.ApiData;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * API接口定义 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface ApiConvert {

    ApiConvert INSTANCE = Mappers.getMapper(ApiConvert.class);

    /**
     * apiDto转换为Api
     *
     * @param apiDto API接口定义DTO对象
     * @return Api
     */
    Api convertApi(ApiDTO apiDto);

    /**
     * apiSaveDto转换为Api
     *
     * @param apiSaveDto API接口定义保存对象
     * @return Api
     */
    @Mapping(target = "requestIsEncrypted", expression = "java(apiSaveDto.getRequestIsEncrypted() != null && apiSaveDto.getRequestIsEncrypted() == 1)")
    @Mapping(target = "responseIsEncrypted", expression = "java(apiSaveDto.getResponseIsEncrypted() != null && apiSaveDto.getResponseIsEncrypted() == 1)")
    Api convertApi(ApiSaveDTO apiSaveDto);

    /**
     * apiUpdateDto转换为Api
     *
     * @param apiUpdateDto API接口定义更新对象
     * @return Api
     */
    @Mapping(target = "requestIsEncrypted", expression = "java(apiUpdateDto.getRequestIsEncrypted() != null && apiUpdateDto.getRequestIsEncrypted() == 1)")
    @Mapping(target = "responseIsEncrypted", expression = "java(apiUpdateDto.getResponseIsEncrypted() != null && apiUpdateDto.getResponseIsEncrypted() == 1)")
    Api convertApi(ApiUpdateDTO apiUpdateDto);

    /**
     * Api转换为ApiVO
     *
     * @param api API接口定义DTO对象
     * @return ApiVO
     */
    ApiVO convertApiVo(Api api);

    /**
     * api列表转换为ApiVO列表
     *
     * @param apiList API接口定义列表
     * @return List<ApiVO>
     */
    List<ApiVO> convertApiVoList(List<Api> apiList);

    /**
     * API接口定义分页对象转换为ApiVO分页对象
     *
     * @param apiPage API接口定义分页对象
     * @return Page<ApiVO>
     */
    Page<ApiVO> convertApiVoPage(Page<Api> apiPage);

    /**
     * API接口定义对象转换为API数据信息对象
     *
     * @param api API接口定义对象
     * @return ApiData
     */
    ApiData convertApiData(Api api);

    /**
     * API接口定义对象转换为API数据信息对象
     *
     * @param apiList API接口定义对象列表
     * @return ApiData
     */
    List<ApiData> convertApiDataList(List<Api> apiList);
}
