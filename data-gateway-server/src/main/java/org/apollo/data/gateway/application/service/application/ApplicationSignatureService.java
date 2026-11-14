package org.apollo.data.gateway.application.service.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationSignatureVO;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignature;

import java.time.Instant;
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
     * 应用ID查询应用签名配置
     *
     * @param appId 应用ID
     * @return ApplicationSignatureVO
     */
    ApplicationSignatureVO getByAppId(String appId);

    /**
     * 管理面签发新签名凭据；SK 只在返回值中一次性交付。
     *
     * @param appId 应用 ID
     * @param validFrom 生效时间
     * @param validUntil 过期时间
     * @return 一次性签发结果
     */
    IssuedApplicationSignature issue(String appId, Instant validFrom, Instant validUntil);

    /**
     * 管理面同 AK 轮换签名凭据。
     *
     * @param accessKeyId 访问密钥
     * @param newValidFrom 新版本生效时间
     * @param newValidUntil 新版本过期时间
     * @return 新版本一次性签发结果
     */
    IssuedApplicationSignature rotate(
            String accessKeyId, Instant newValidFrom, Instant newValidUntil);

    /**
     * 按 (AK,keyVersion) 精确吊销。
     *
     * @param accessKeyId 访问密钥
     * @param keyVersion 密钥版本
     * @param reason 审计原因
     */
    void revoke(String accessKeyId, Integer keyVersion, String reason);

    /**
     * 清理 RETIRING 重叠窗口到期的凭据。
     *
     * @param overlap 重叠窗口
     * @return 清理数量
     */
    int retireExpired(java.time.Duration overlap);
}
