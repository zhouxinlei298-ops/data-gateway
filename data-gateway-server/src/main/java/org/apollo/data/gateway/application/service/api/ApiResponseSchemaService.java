package org.apollo.data.gateway.application.service.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseSchemaDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseSchemaSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseSchemaUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiResponseSchemaVO;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseSchema;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * API响应体结构定义 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface ApiResponseSchemaService {


    /**
     * API响应体结构定义分页条件查询
     *
     * @param page                  分页入参
     * @param apiResponseSchemaDto: API响应体结构定义DTO分页查询对象
     * @return Page<ApiResponseSchemaVO>
     */
    Page<ApiResponseSchemaVO> page(Page<ApiResponseSchema> page, ApiResponseSchemaDTO apiResponseSchemaDto);


    /**
     * API响应体结构定义集合条件查询
     *
     * @param apiResponseSchemaDto: API响应体结构定义DTO查询对象
     * @return List<ApiResponseSchemaVO>
     */
    List<ApiResponseSchemaVO> list(ApiResponseSchemaDTO apiResponseSchemaDto);


    /**
     * 根据id查询API响应体结构定义
     *
     * @param id id
     * @return ApiResponseSchemaVO
     */
    ApiResponseSchemaVO getById(Long id);

    /**
     * 新增API响应体结构定义
     *
     * @param apiResponseSchemaSaveDto API响应体结构定义新增DTO
     * @return boolean
     */
    boolean save(ApiResponseSchemaSaveDTO apiResponseSchemaSaveDto);


    /**
     * 修改API响应体结构定义
     *
     * @param apiResponseSchemaUpdateDto API响应体结构定义修改DTO
     * @return boolean
     */
    boolean updateById(ApiResponseSchemaUpdateDTO apiResponseSchemaUpdateDto);


    /**
     * 根据id删除API响应体结构定义
     *
     * @param id id
     * @return boolean
     */
    boolean deleteById(Long id);


    /**
     * Excel导入
     *
     * @param multipartFile 文件
     * @return Integer
     */
    Integer importExcel(MultipartFile multipartFile);


    /**
     * Excel导出
     *
     * @param apiResponseSchemaDto API响应体结构定义导出DTO
     * @param response             http response
     */
    void exportData(ApiResponseSchemaDTO apiResponseSchemaDto, HttpServletResponse response);
}
