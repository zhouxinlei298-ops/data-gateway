package org.apollo.data.gateway.application.service.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseFieldDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseFieldSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseFieldUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiResponseFieldVO;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * API响应字段定义 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface ApiResponseFieldService {


    /**
     * API响应字段定义分页条件查询
     *
     * @param page                 分页入参
     * @param apiResponseFieldDto: API响应字段定义DTO分页查询对象
     * @return Page<ApiResponseFieldVO>
     */
    Page<ApiResponseFieldVO> page(Page<ApiResponseField> page, ApiResponseFieldDTO apiResponseFieldDto);


    /**
     * API响应字段定义集合条件查询
     *
     * @param apiResponseFieldDto: API响应字段定义DTO查询对象
     * @return List<ApiResponseFieldVO>
     */
    List<ApiResponseFieldVO> list(ApiResponseFieldDTO apiResponseFieldDto);


    /**
     * 根据id查询API响应字段定义
     *
     * @param id id
     * @return ApiResponseFieldVO
     */
    ApiResponseFieldVO getById(Long id);

    /**
     * 新增API响应字段定义
     *
     * @param apiResponseFieldSaveDto API响应字段定义新增DTO
     * @return boolean
     */
    boolean save(ApiResponseFieldSaveDTO apiResponseFieldSaveDto);


    /**
     * 修改API响应字段定义
     *
     * @param apiResponseFieldUpdateDto API响应字段定义修改DTO
     * @return boolean
     */
    boolean updateById(ApiResponseFieldUpdateDTO apiResponseFieldUpdateDto);


    /**
     * 根据id删除API响应字段定义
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
     * @param apiResponseFieldDto API响应字段定义导出DTO
     * @param response            http response
     */
    void exportData(ApiResponseFieldDTO apiResponseFieldDto, HttpServletResponse response);
}
