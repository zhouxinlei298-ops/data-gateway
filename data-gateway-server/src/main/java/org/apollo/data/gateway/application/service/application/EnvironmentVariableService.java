package org.apollo.data.gateway.application.service.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletResponse;
import org.apollo.data.gateway.domain.model.dto.application.EnvironmentVariableDTO;
import org.apollo.data.gateway.domain.model.dto.application.EnvironmentVariableSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.EnvironmentVariableUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.EnvironmentVariableVO;
import org.apollo.data.gateway.infrastructure.entity.application.EnvironmentVariable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * 应用环境变量 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-02
 */
public interface EnvironmentVariableService {


    /**
     * 应用环境变量分页条件查询
     *
     * @param page                    分页入参
     * @param environmentVariableDto: 应用环境变量DTO分页查询对象
     * @return Page<EnvironmentVariableVO>
     */
    Page<EnvironmentVariableVO> page(Page<EnvironmentVariable> page, EnvironmentVariableDTO environmentVariableDto);


    /**
     * 应用环境变量集合条件查询
     *
     * @param environmentVariableDto: 应用环境变量DTO查询对象
     * @return List<EnvironmentVariableVO>
     */
    List<EnvironmentVariableVO> list(EnvironmentVariableDTO environmentVariableDto);


    /**
     * 根据id查询应用环境变量
     *
     * @param id id
     * @return EnvironmentVariableVO
     */
    EnvironmentVariableVO getById(Long id);

    /**
     * 新增应用环境变量
     *
     * @param environmentVariableSaveDto 应用环境变量新增DTO
     * @return boolean
     */
    boolean save(EnvironmentVariableSaveDTO environmentVariableSaveDto);


    /**
     * 修改应用环境变量
     *
     * @param environmentVariableUpdateDto 应用环境变量修改DTO
     * @return boolean
     */
    boolean updateById(EnvironmentVariableUpdateDTO environmentVariableUpdateDto);


    /**
     * 根据id删除应用环境变量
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
     * @param environmentVariableDto 应用环境变量导出DTO
     * @param response               http response
     */
    void exportData(EnvironmentVariableDTO environmentVariableDto, HttpServletResponse response);
}
