package org.apollo.data.gateway.application.service.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationCryptoDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationCryptoSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationCryptoUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationCryptoVO;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationCrypto;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * 应用加密配置 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface ApplicationCryptoService {


    /**
     * 应用加密配置分页条件查询
     *
     * @param page                  分页入参
     * @param applicationCryptoDto: 应用加密配置DTO分页查询对象
     * @return Page<ApplicationCryptoVO>
     */
    Page<ApplicationCryptoVO> page(Page<ApplicationCrypto> page, ApplicationCryptoDTO applicationCryptoDto);


    /**
     * 应用加密配置集合条件查询
     *
     * @param applicationCryptoDto: 应用加密配置DTO查询对象
     * @return List<ApplicationCryptoVO>
     */
    List<ApplicationCryptoVO> list(ApplicationCryptoDTO applicationCryptoDto);


    /**
     * 根据id查询应用加密配置
     *
     * @param id id
     * @return ApplicationCryptoVO
     */
    ApplicationCryptoVO getById(Long id);

    /**
     * 新增应用加密配置
     *
     * @param applicationCryptoSaveDto 应用加密配置新增DTO
     * @return boolean
     */
    boolean save(ApplicationCryptoSaveDTO applicationCryptoSaveDto);


    /**
     * 修改应用加密配置
     *
     * @param applicationCryptoUpdateDto 应用加密配置修改DTO
     * @return boolean
     */
    boolean updateById(ApplicationCryptoUpdateDTO applicationCryptoUpdateDto);


    /**
     * 根据id删除应用加密配置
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
     * @param applicationCryptoDto 应用加密配置导出DTO
     * @param response             http response
     */
    void exportData(ApplicationCryptoDTO applicationCryptoDto, HttpServletResponse response);
}
