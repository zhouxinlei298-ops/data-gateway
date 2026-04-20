package org.apollo.data.gateway.application.service.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestFieldDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestFieldSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestFieldUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiRequestFieldVO;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * API请求字段定义 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface ApiRequestFieldService {


    /**
     * API请求字段定义分页条件查询
     *
     * @param page                分页入参
     * @param apiRequestFieldDto: API请求字段定义DTO分页查询对象
     * @return Page<ApiRequestFieldVO>
     */
    Page<ApiRequestFieldVO> page(Page<ApiRequestField> page, ApiRequestFieldDTO apiRequestFieldDto);


    /**
     * API请求字段定义集合条件查询
     *
     * @param apiRequestFieldDto: API请求字段定义DTO查询对象
     * @return List<ApiRequestFieldVO>
     */
    List<ApiRequestFieldVO> list(ApiRequestFieldDTO apiRequestFieldDto);


    /**
     * 根据id查询API请求字段定义
     *
     * @param id id
     * @return ApiRequestFieldVO
     */
    ApiRequestFieldVO getById(Long id);

    /**
     * 新增API请求字段定义
     *
     * @param apiRequestFieldSaveDto API请求字段定义新增DTO
     * @return boolean
     */
    boolean save(ApiRequestFieldSaveDTO apiRequestFieldSaveDto);
    
    /**
     * 修改API请求字段定义
     *
     * @param apiRequestFieldUpdateDto API请求字段定义修改DTO
     * @return boolean
     */
    boolean updateById(ApiRequestFieldUpdateDTO apiRequestFieldUpdateDto);


    /**
     * 根据id删除API请求字段定义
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
     * @param apiRequestFieldDto API请求字段定义导出DTO
     * @param response           http response
     */
    void exportData(ApiRequestFieldDTO apiRequestFieldDto, HttpServletResponse response);
}
