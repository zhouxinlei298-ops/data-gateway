package org.apollo.data.gateway.domain.convert.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationSignatureExportVO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationSignatureVO;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignature;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * 应用签名配置 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface ApplicationSignatureConvert {

    ApplicationSignatureConvert INSTANCE = Mappers.getMapper(ApplicationSignatureConvert.class);

    /**
     * applicationSignatureDto转换为ApplicationSignature
     *
     * @param applicationSignatureDto 应用签名配置DTO对象
     * @return ApplicationSignature
     */
    ApplicationSignature convertApplicationSignature(ApplicationSignatureDTO applicationSignatureDto);

    /**
     * applicationSignatureSaveDto转换为ApplicationSignature
     *
     * @param applicationSignatureSaveDto 应用签名配置保存对象
     * @return ApplicationSignature
     */
    ApplicationSignature convertApplicationSignature(ApplicationSignatureSaveDTO applicationSignatureSaveDto);

    /**
     * applicationSignatureUpdateDto转换为ApplicationSignature
     *
     * @param applicationSignatureUpdateDto 应用签名配置更新对象
     * @return ApplicationSignature
     */
    ApplicationSignature convertApplicationSignature(ApplicationSignatureUpdateDTO applicationSignatureUpdateDto);

    /**
     * ApplicationSignature转换为ApplicationSignatureVO
     *
     * @param applicationSignature 应用签名配置DTO对象
     * @return ApplicationSignatureVO
     */
    ApplicationSignatureVO convertApplicationSignatureVo(ApplicationSignature applicationSignature);

    /**
     * applicationSignature列表转换为ApplicationSignatureVO列表
     *
     * @param applicationSignatureList 应用签名配置列表
     * @return List<ApplicationSignatureVO>
     */
    List<ApplicationSignatureVO> convertApplicationSignatureVoList(List<ApplicationSignature> applicationSignatureList);

    /**
     * 应用签名配置分页对象转换为ApplicationSignatureVO分页对象
     *
     * @param applicationSignaturePage 应用签名配置分页对象
     * @return Page<ApplicationSignatureVO>
     */
    Page<ApplicationSignatureVO> convertApplicationSignatureVoPage(Page<ApplicationSignature> applicationSignaturePage);

    /**
     * 应用签名配置对象转化为ApplicationSignatureExportVO对象
     *
     * @param applicationSignature 应用签名配置
     * @return ApplicationSignatureExportVO
     */
    ApplicationSignatureExportVO convertApplicationSignatureExportVo(ApplicationSignature applicationSignature);
}
