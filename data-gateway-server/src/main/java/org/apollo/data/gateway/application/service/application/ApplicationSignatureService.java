package org.apollo.data.gateway.application.service.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationSignatureVO;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignature;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * 应用签名配置 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface ApplicationSignatureService {


    /**
     * 应用签名配置分页条件查询
     *
     * @param page                     分页入参
     * @param applicationSignatureDto: 应用签名配置DTO分页查询对象
     * @return Page<ApplicationSignatureVO>
     */
    Page<ApplicationSignatureVO> page(Page<ApplicationSignature> page, ApplicationSignatureDTO applicationSignatureDto);


    /**
     * 应用签名配置集合条件查询
     *
     * @param applicationSignatureDto: 应用签名配置DTO查询对象
     * @return List<ApplicationSignatureVO>
     */
    List<ApplicationSignatureVO> list(ApplicationSignatureDTO applicationSignatureDto);


    /**
     * 根据id查询应用签名配置
     *
     * @param id id
     * @return ApplicationSignatureVO
     */
    ApplicationSignatureVO getById(Long id);

    /**
     * 新增应用签名配置
     *
     * @param applicationSignatureSaveDto 应用签名配置新增DTO
     * @return boolean
     */
    boolean save(ApplicationSignatureSaveDTO applicationSignatureSaveDto);


    /**
     * 修改应用签名配置
     *
     * @param applicationSignatureUpdateDto 应用签名配置修改DTO
     * @return boolean
     */
    boolean updateById(ApplicationSignatureUpdateDTO applicationSignatureUpdateDto);


    /**
     * 根据id删除应用签名配置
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
     * @param applicationSignatureDto 应用签名配置导出DTO
     * @param response                http response
     */
    void exportData(ApplicationSignatureDTO applicationSignatureDto, HttpServletResponse response);
}
