package org.apollo.data.gateway.application.service.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletResponse;
import org.apollo.data.gateway.domain.model.dto.api.ModelDataScopeDTO;
import org.apollo.data.gateway.domain.model.dto.api.ModelDataScopeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ModelDataScopeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ModelDataScopeVO;
import org.apollo.data.gateway.infrastructure.entity.api.ModelDataScope;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * 模型数据租户范围 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-07-03 09:20:31
 */
public interface ModelDataScopeService {


    /**
     * 模型数据租户范围分页条件查询
     *
     * @param page               分页入参
     * @param modelDataScopeDto: 模型数据租户范围DTO分页查询对象
     * @return Page<ModelDataScopeVO>
     */
    Page<ModelDataScopeVO> page(Page<ModelDataScope> page, ModelDataScopeDTO modelDataScopeDto);


    /**
     * 模型数据租户范围集合条件查询
     *
     * @param modelDataScopeDto: 模型数据租户范围DTO查询对象
     * @return List<ModelDataScopeVO>
     */
    List<ModelDataScopeVO> list(ModelDataScopeDTO modelDataScopeDto);


    /**
     * 根据id查询模型数据租户范围
     *
     * @param id id
     * @return ModelDataScopeVO
     */
    ModelDataScopeVO getById(Long id);

    /**
     * 新增模型数据租户范围
     *
     * @param modelDataScopeSaveDto 模型数据租户范围新增DTO
     * @return boolean
     */
    boolean save(ModelDataScopeSaveDTO modelDataScopeSaveDto);


    /**
     * 修改模型数据租户范围
     *
     * @param modelDataScopeUpdateDto 模型数据租户范围修改DTO
     * @return boolean
     */
    boolean updateById(ModelDataScopeUpdateDTO modelDataScopeUpdateDto);


    /**
     * 根据id删除模型数据租户范围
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
     * @param modelDataScopeDto 模型数据租户范围导出DTO
     * @param response          http response
     */
    void exportData(ModelDataScopeDTO modelDataScopeDto, HttpServletResponse response);
}
