package org.apollo.data.gateway.application.service.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.api.ApiHeaderDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiHeaderSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiHeaderUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiHeaderVO;
import org.apollo.data.gateway.infrastructure.entity.api.ApiHeader;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * API请求头定义 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface ApiHeaderService {


    /**
     * API请求头定义分页条件查询
     *
     * @param page          分页入参
     * @param apiHeaderDto: API请求头定义DTO分页查询对象
     * @return Page<ApiHeaderVO>
     */
    Page<ApiHeaderVO> page(Page<ApiHeader> page, ApiHeaderDTO apiHeaderDto);


    /**
     * API请求头定义集合条件查询
     *
     * @param apiHeaderDto: API请求头定义DTO查询对象
     * @return List<ApiHeaderVO>
     */
    List<ApiHeaderVO> list(ApiHeaderDTO apiHeaderDto);


    /**
     * 根据id查询API请求头定义
     *
     * @param id id
     * @return ApiHeaderVO
     */
    ApiHeaderVO getById(Long id);

    /**
     * 新增API请求头定义
     *
     * @param apiHeaderSaveDto API请求头定义新增DTO
     * @return boolean
     */
    boolean save(ApiHeaderSaveDTO apiHeaderSaveDto);


    /**
     * 修改API请求头定义
     *
     * @param apiHeaderUpdateDto API请求头定义修改DTO
     * @return boolean
     */
    boolean updateById(ApiHeaderUpdateDTO apiHeaderUpdateDto);


    /**
     * 根据id删除API请求头定义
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
     * @param apiHeaderDto API请求头定义导出DTO
     * @param response     http response
     */
    void exportData(ApiHeaderDTO apiHeaderDto, HttpServletResponse response);
}
