package org.apollo.data.gateway.application.service.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.system.TenantInfoDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantInfoSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantInfoUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.TenantInfoVO;
import org.apollo.data.gateway.infrastructure.entity.system.TenantInfo;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * 租户信息 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface TenantInfoService {


    /**
     * 租户信息分页条件查询
     *
     * @param page           分页入参
     * @param tenantInfoDto: 租户信息DTO分页查询对象
     * @return Page<TenantInfoVO>
     */
    Page<TenantInfoVO> page(Page<TenantInfo> page, TenantInfoDTO tenantInfoDto);


    /**
     * 租户信息集合条件查询
     *
     * @param tenantInfoDto: 租户信息DTO查询对象
     * @return List<TenantInfoVO>
     */
    List<TenantInfoVO> list(TenantInfoDTO tenantInfoDto);


    /**
     * 根据id查询租户信息
     *
     * @param id id
     * @return TenantInfoVO
     */
    TenantInfoVO getById(Long id);

    /**
     * 新增租户信息
     *
     * @param tenantInfoSaveDto 租户信息新增DTO
     * @return boolean
     */
    boolean save(TenantInfoSaveDTO tenantInfoSaveDto);


    /**
     * 修改租户信息
     *
     * @param tenantInfoUpdateDto 租户信息修改DTO
     * @return boolean
     */
    boolean updateById(TenantInfoUpdateDTO tenantInfoUpdateDto);


    /**
     * 根据id删除租户信息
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
     * @param tenantInfoDto 租户信息导出DTO
     * @param response      http response
     */
    void exportData(TenantInfoDTO tenantInfoDto, HttpServletResponse response);
}
