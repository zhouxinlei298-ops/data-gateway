package org.apollo.data.gateway.application.service.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestSchemaDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestSchemaSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestSchemaUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiRequestSchemaVO;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestSchema;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * API请求体结构定义 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface ApiRequestSchemaService {


    /**
     * API请求体结构定义分页条件查询
     *
     * @param page                 分页入参
     * @param apiRequestSchemaDto: API请求体结构定义DTO分页查询对象
     * @return Page<ApiRequestSchemaVO>
     */
    Page<ApiRequestSchemaVO> page(Page<ApiRequestSchema> page, ApiRequestSchemaDTO apiRequestSchemaDto);


    /**
     * API请求体结构定义集合条件查询
     *
     * @param apiRequestSchemaDto: API请求体结构定义DTO查询对象
     * @return List<ApiRequestSchemaVO>
     */
    List<ApiRequestSchemaVO> list(ApiRequestSchemaDTO apiRequestSchemaDto);


    /**
     * 根据id查询API请求体结构定义
     *
     * @param id id
     * @return ApiRequestSchemaVO
     */
    ApiRequestSchemaVO getById(Long id);

    /**
     * 新增API请求体结构定义
     *
     * @param apiRequestSchemaSaveDto API请求体结构定义新增DTO
     * @return boolean
     */
    boolean save(ApiRequestSchemaSaveDTO apiRequestSchemaSaveDto);


    /**
     * 修改API请求体结构定义
     *
     * @param apiRequestSchemaUpdateDto API请求体结构定义修改DTO
     * @return boolean
     */
    boolean updateById(ApiRequestSchemaUpdateDTO apiRequestSchemaUpdateDto);


    /**
     * 根据id删除API请求体结构定义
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
     * @param apiRequestSchemaDto API请求体结构定义导出DTO
     * @param response            http response
     */
    void exportData(ApiRequestSchemaDTO apiRequestSchemaDto, HttpServletResponse response);
}
