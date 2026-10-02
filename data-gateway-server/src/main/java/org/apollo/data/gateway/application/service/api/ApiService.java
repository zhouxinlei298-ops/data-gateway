package org.apollo.data.gateway.application.service.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletResponse;
import org.apollo.data.gateway.domain.model.dto.api.ApiDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiVO;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * <p>
 * API接口定义 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface ApiService {


    /**
     * API接口定义分页条件查询
     *
     * @param page    分页入参
     * @param apiDto: API接口定义DTO分页查询对象
     * @return Page<ApiVO>
     */
    Page<ApiVO> page(Page<Api> page, ApiDTO apiDto);


    /**
     * API接口定义集合条件查询
     *
     * @param apiDto: API接口定义DTO查询对象
     * @return List<ApiVO>
     */
    List<ApiVO> list(ApiDTO apiDto);

    /**
     * 任务配置 API 候选集合查询。
     *
     * @param apiDto API接口定义DTO查询对象
     * @return List<ApiVO>
     */
    List<ApiVO> filterList(ApiDTO apiDto);


    /**
     * 根据id查询API接口定义
     *
     * @param id id
     * @return ApiVO
     */
    ApiVO getById(Long id);

    /**
     * 根据应用ID和模型编码查询API接口定义
     *
     * @param appId     应用ID
     * @param modelCode 模型编码
     * @return ApiVO
     */
    ApiVO getApiByModelCode(String appId, String modelCode);

    /**
     * 新增API接口定义
     *
     * @param apiSaveDto API接口定义新增DTO
     * @return boolean
     */
    boolean save(ApiSaveDTO apiSaveDto);


    /**
     * 修改API接口定义
     *
     * @param apiUpdateDto API接口定义修改DTO
     * @return boolean
     */
    boolean updateById(ApiUpdateDTO apiUpdateDto);


    /**
     * 根据id删除API接口定义
     *
     * @param id id
     * @return boolean
     */
    boolean deleteById(Long id);


    /**
     * JSON API配置导入；导入方式为空时默认覆盖导入。
     *
     * @param multipartFile JSON配置文件
     * @param importMode    FULL_COVER / UPDATE_COVER，为空时默认 UPDATE_COVER
     * @return Boolean
     * @throws IOException IOException
     */
    Boolean importExcel(MultipartFile multipartFile, String importMode) throws IOException;


    /**
     * Excel导出
     *
     * @param apiDto   API接口定义导出DTO
     * @param response http response
     */
    void exportData(ApiDTO apiDto, HttpServletResponse response);

    /**
     * 刷新接口缓存：先清理缓存，再重建最新缓存。
     *
     * @param apiDto API接口定义查询DTO
     * @return boolean
     */
    boolean refreshCache(ApiDTO apiDto);
}
