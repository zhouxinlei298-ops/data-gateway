package org.apollo.data.gateway.application.service.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletResponse;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationVO;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * <p>
 * 应用信息 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface ApplicationService {


    /**
     * 应用信息分页条件查询
     *
     * @param page            分页入参
     * @param applicationDto: 应用信息DTO分页查询对象
     * @return Page<ApplicationVO>
     */
    Page<ApplicationVO> page(Page<Application> page, ApplicationDTO applicationDto);


    /**
     * 应用信息集合条件查询
     *
     * @param applicationDto: 应用信息DTO查询对象
     * @return List<ApplicationVO>
     */
    List<ApplicationVO> list(ApplicationDTO applicationDto);


    /**
     * 根据id查询应用信息
     *
     * @param id id
     * @return ApplicationVO
     */
    ApplicationVO getById(Long id);

    /**
     * 根据应用ID查询应用
     *
     * @param appId 应用ID
     * @return ApplicationVO
     */
    ApplicationVO getByAppId(String appId);

    /**
     * 新增应用信息
     *
     * @param applicationSaveDto 应用信息新增DTO
     * @return boolean
     */
    boolean save(ApplicationSaveDTO applicationSaveDto);


    /**
     * 修改应用信息
     *
     * @param applicationUpdateDto 应用信息修改DTO
     * @return boolean
     */
    boolean updateById(ApplicationUpdateDTO applicationUpdateDto);


    /**
     * 根据id删除应用信息
     *
     * @param id id
     * @return boolean
     */
    boolean deleteById(Long id);


    /**
     * Excel导入
     *
     * @param multipartFile 文件
     * @param importMode    导入方式
     * @param generateAppId 是否生成appId
     * @return Integer
     */
    Integer importExcel(MultipartFile multipartFile, String importMode, Boolean generateAppId) throws IOException;


    /**
     * Excel导出
     *
     * @param applicationDto 应用信息导出DTO
     * @param response       http response
     */
    void exportData(ApplicationDTO applicationDto, HttpServletResponse response);

    /**
     * 刷新应用缓存：先清理缓存，再重建最新缓存。
     *
     * @param applicationDto 应用信息查询DTO
     * @return boolean
     */
    boolean refreshCache(ApplicationDTO applicationDto);
}
