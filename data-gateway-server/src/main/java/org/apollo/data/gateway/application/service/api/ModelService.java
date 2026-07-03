package org.apollo.data.gateway.application.service.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletResponse;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelInfoDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiModelInfoVO;
import org.apollo.data.gateway.infrastructure.entity.api.Model;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * <p>
 * 模型 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface ModelService {


    /**
     * 模型分页条件查询
     *
     * @param page             分页入参
     * @param apiModelInfoDto: 模型DTO分页查询对象
     * @return Page<ApiModelVO>
     */
    Page<ApiModelInfoVO> page(Page<Model> page, ApiModelInfoDTO apiModelInfoDto);


    /**
     * 模型集合条件查询
     *
     * @param apiModelInfoDto: 模型DTO查询对象
     * @return List<ApiModelVO>
     */
    List<ApiModelInfoVO> list(ApiModelInfoDTO apiModelInfoDto);

    /**
     * 根据编码去重查询模型集合
     *
     * @param apiModelInfoDto 模型DTO查询对象
     * @return List<ApiModelInfoVO>
     */
    List<ApiModelInfoVO> apiModelFilterList(ApiModelInfoDTO apiModelInfoDto);


    /**
     * 根据id查询模型
     *
     * @param id id
     * @return ApiModelVO
     */
    ApiModelInfoVO getById(Long id);

    /**
     * 新增模型
     *
     * @param apiModelSaveDto 模型新增DTO
     * @return boolean
     */
    boolean save(ApiModelSaveDTO apiModelSaveDto);


    /**
     * 修改模型
     *
     * @param apiModelUpdateDto 模型修改DTO
     * @return boolean
     */
    boolean updateById(ApiModelUpdateDTO apiModelUpdateDto);


    /**
     * 根据id删除模型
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
    Integer importExcel(MultipartFile multipartFile, String importMode) throws IOException;


    /**
     * Excel导出
     *
     * @param apiModelInfoDto 模型导出DTO
     * @param response        http response
     */
    void exportData(ApiModelInfoDTO apiModelInfoDto, HttpServletResponse response);

    /**
     * 刷新模型相关缓存：先清理缓存，再重建最新缓存。
     *
     * @param apiModelInfoDto 模型查询DTO
     * @return boolean
     */
    boolean refreshCache(ApiModelInfoDTO apiModelInfoDto);
}
