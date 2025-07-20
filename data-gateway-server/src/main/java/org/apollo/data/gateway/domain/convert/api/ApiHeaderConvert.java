package org.apollo.data.gateway.domain.convert.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.api.ApiHeaderDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiHeaderSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiHeaderUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiHeaderVO;
import org.apollo.data.gateway.infrastructure.entity.api.ApiHeader;
import org.apollo.gateway.common.entity.HeaderData;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * API请求头定义 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface ApiHeaderConvert {

    ApiHeaderConvert INSTANCE = Mappers.getMapper(ApiHeaderConvert.class);

    /**
     * apiHeaderDto转换为ApiHeader
     *
     * @param apiHeaderDto API请求头定义DTO对象
     * @return ApiHeader
     */
    ApiHeader convertApiHeader(ApiHeaderDTO apiHeaderDto);

    /**
     * apiHeaderSaveDto转换为ApiHeader
     *
     * @param apiHeaderSaveDto API请求头定义保存对象
     * @return ApiHeader
     */
    ApiHeader convertApiHeader(ApiHeaderSaveDTO apiHeaderSaveDto);

    /**
     * apiHeaderUpdateDto转换为ApiHeader
     *
     * @param apiHeaderUpdateDto API请求头定义更新对象
     * @return ApiHeader
     */
    ApiHeader convertApiHeader(ApiHeaderUpdateDTO apiHeaderUpdateDto);

    /**
     * ApiHeader转换为ApiHeaderVO
     *
     * @param apiHeader API请求头定义DTO对象
     * @return ApiHeaderVO
     */
    ApiHeaderVO convertApiHeaderVo(ApiHeader apiHeader);

    /**
     * apiHeader列表转换为ApiHeaderVO列表
     *
     * @param apiHeaderList API请求头定义列表
     * @return List<ApiHeaderVO>
     */
    List<ApiHeaderVO> convertApiHeaderVoList(List<ApiHeader> apiHeaderList);

    /**
     * API请求头定义分页对象转换为ApiHeaderVO分页对象
     *
     * @param apiHeaderPage API请求头定义分页对象
     * @return Page<ApiHeaderVO>
     */
    Page<ApiHeaderVO> convertApiHeaderVoPage(Page<ApiHeader> apiHeaderPage);

    List<ApiHeader> convertApiHeaderList(List<HeaderData> headerDataList);

    List<HeaderData> convertHeaderDataList(List<ApiHeader> apiHeaders);
}
