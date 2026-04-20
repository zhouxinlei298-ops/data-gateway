package org.apollo.data.gateway.application.service.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelDataDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelDataSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelDataUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiModelDataVO;
import org.apollo.data.gateway.infrastructure.entity.api.ApiModelData;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * API模型数据 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface ApiModelDataService {


    /**
     * API模型数据分页条件查询
     *
     * @param page             分页入参
     * @param apiModelDataDto: API模型数据DTO分页查询对象
     * @return Page<ApiModelDataVO>
     */
    Page<ApiModelDataVO> page(Page<ApiModelData> page, ApiModelDataDTO apiModelDataDto);


    /**
     * API模型数据集合条件查询
     *
     * @param apiModelDataDto: API模型数据DTO查询对象
     * @return List<ApiModelDataVO>
     */
    List<ApiModelDataVO> list(ApiModelDataDTO apiModelDataDto);

    /**
     * API模型数据列表过滤查询
     *
     * @param apiModelDataDto API模型数据DTO对象
     * @return List<ApiModelDataVO>
     */
    List<ApiModelDataVO> apiModelDataFilterList(ApiModelDataDTO apiModelDataDto);


    /**
     * 根据id查询API模型数据
     *
     * @param id id
     * @return ApiModelDataVO
     */
    ApiModelDataVO getById(Long id);

    /**
     * 新增API模型数据
     *
     * @param apiModelDataSaveDto API模型数据新增DTO
     * @return boolean
     */
    boolean save(ApiModelDataSaveDTO apiModelDataSaveDto);


    /**
     * 修改API模型数据
     *
     * @param apiModelDataUpdateDto API模型数据修改DTO
     * @return boolean
     */
    boolean updateById(ApiModelDataUpdateDTO apiModelDataUpdateDto);


    /**
     * 根据id删除API模型数据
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
     * @param apiModelDataDto API模型数据导出DTO
     * @param response        http response
     */
    void exportData(ApiModelDataDTO apiModelDataDto, HttpServletResponse response);
}
