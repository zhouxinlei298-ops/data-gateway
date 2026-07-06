package org.apollo.data.gateway.application.service.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletResponse;
import org.apollo.data.gateway.domain.model.dto.api.ModelScopeDTO;
import org.apollo.data.gateway.domain.model.dto.api.ModelScopeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ModelScopeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ModelScopeVO;
import org.apollo.data.gateway.infrastructure.entity.api.ModelScope;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * 模型租户范围 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-07-03 09:20:31
 */
public interface ModelScopeService {


    /**
     * 模型租户范围分页条件查询
     *
     * @param page           分页入参
     * @param modelScopeDto: 模型租户范围DTO分页查询对象
     * @return Page<ModelScopeVO>
     */
    Page<ModelScopeVO> page(Page<ModelScope> page, ModelScopeDTO modelScopeDto);


    /**
     * 模型租户范围集合条件查询
     *
     * @param modelScopeDto: 模型租户范围DTO查询对象
     * @return List<ModelScopeVO>
     */
    List<ModelScopeVO> list(ModelScopeDTO modelScopeDto);


    /**
     * 根据id查询模型租户范围
     *
     * @param id id
     * @return ModelScopeVO
     */
    ModelScopeVO getById(Long id);

    /**
     * 新增模型租户范围
     *
     * @param modelScopeSaveDto 模型租户范围新增DTO
     * @return boolean
     */
    boolean save(ModelScopeSaveDTO modelScopeSaveDto);


    /**
     * 修改模型租户范围
     *
     * @param modelScopeUpdateDto 模型租户范围修改DTO
     * @return boolean
     */
    boolean updateById(ModelScopeUpdateDTO modelScopeUpdateDto);


    /**
     * 根据id删除模型租户范围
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
     * @param modelScopeDto 模型租户范围导出DTO
     * @param response      http response
     */
    void exportData(ModelScopeDTO modelScopeDto, HttpServletResponse response);
}
