package org.apollo.data.gateway.application.service.application;

import org.apollo.data.gateway.infrastructure.entity.application.EnvironmentVariable;
import org.apollo.data.gateway.domain.model.vo.application.EnvironmentVariableVO;
import org.apollo.data.gateway.domain.model.dto.application.EnvironmentVariableSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.EnvironmentVariableUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.application.EnvironmentVariableDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;
import javax.servlet.http.HttpServletResponse;

/**
 * <p>
 * API请求头定义 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-02
 */
public interface EnvironmentVariableService {


    /**
    * API请求头定义分页条件查询
    * @param page 分页入参
    * @param environmentVariableDto: API请求头定义DTO分页查询对象
    * @return Page<EnvironmentVariableVO>
    */
    Page<EnvironmentVariableVO> page(Page<EnvironmentVariable> page, EnvironmentVariableDTO environmentVariableDto);


    /**
     * API请求头定义集合条件查询
     * @param environmentVariableDto: API请求头定义DTO查询对象
     * @return List<EnvironmentVariableVO>
     */
    List<EnvironmentVariableVO> list(EnvironmentVariableDTO environmentVariableDto);


    /**
     * 根据id查询API请求头定义
     * @param id id
     * @return EnvironmentVariableVO
     */
    EnvironmentVariableVO getById(Long id);

    /**
     * 新增API请求头定义
     * @param environmentVariableSaveDto API请求头定义新增DTO
     * @return boolean
     */
     boolean save(EnvironmentVariableSaveDTO environmentVariableSaveDto);


    /**
     * 修改API请求头定义
     * @param environmentVariableUpdateDto API请求头定义修改DTO
     * @return boolean
     */
     boolean updateById(EnvironmentVariableUpdateDTO environmentVariableUpdateDto);


    /**
     * 根据id删除API请求头定义
     * @param id id
     * @return boolean
     */
     boolean deleteById(Long id);


    /**
     * Excel导入
     * @param multipartFile 文件
     * @return Integer
     */
     Integer importExcel(MultipartFile multipartFile);


     /**
      * Excel导出
      * @param environmentVariableDto API请求头定义导出DTO
      * @param response http response
      */
     void exportData(EnvironmentVariableDTO environmentVariableDto, HttpServletResponse response);
}
