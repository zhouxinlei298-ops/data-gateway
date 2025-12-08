package org.apollo.data.gateway.domain.convert.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationCryptoDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationCryptoSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationCryptoUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationCryptoExportVO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationCryptoVO;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationCrypto;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * 应用加密配置 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface ApplicationCryptoConvert {

    ApplicationCryptoConvert INSTANCE = Mappers.getMapper(ApplicationCryptoConvert.class);

    /**
     * applicationCryptoDto转换为ApplicationCrypto
     *
     * @param applicationCryptoDto 应用加密配置DTO对象
     * @return ApplicationCrypto
     */
    ApplicationCrypto convertApplicationCrypto(ApplicationCryptoDTO applicationCryptoDto);

    /**
     * applicationCryptoSaveDto转换为ApplicationCrypto
     *
     * @param applicationCryptoSaveDto 应用加密配置保存对象
     * @return ApplicationCrypto
     */
    ApplicationCrypto convertApplicationCrypto(ApplicationCryptoSaveDTO applicationCryptoSaveDto);

    /**
     * applicationCryptoUpdateDto转换为ApplicationCrypto
     *
     * @param applicationCryptoUpdateDto 应用加密配置更新对象
     * @return ApplicationCrypto
     */
    ApplicationCrypto convertApplicationCrypto(ApplicationCryptoUpdateDTO applicationCryptoUpdateDto);

    /**
     * ApplicationCrypto转换为ApplicationCryptoVO
     *
     * @param applicationCrypto 应用加密配置DTO对象
     * @return ApplicationCryptoVO
     */
    ApplicationCryptoVO convertApplicationCryptoVo(ApplicationCrypto applicationCrypto);

    /**
     * applicationCrypto列表转换为ApplicationCryptoVO列表
     *
     * @param applicationCryptoList 应用加密配置列表
     * @return List<ApplicationCryptoVO>
     */
    List<ApplicationCryptoVO> convertApplicationCryptoVoList(List<ApplicationCrypto> applicationCryptoList);

    /**
     * 应用加密配置分页对象转换为ApplicationCryptoVO分页对象
     *
     * @param applicationCryptoPage 应用加密配置分页对象
     * @return Page<ApplicationCryptoVO>
     */
    Page<ApplicationCryptoVO> convertApplicationCryptoVoPage(Page<ApplicationCrypto> applicationCryptoPage);

    ApplicationCryptoExportVO convertApplicationCryptoExportVo(ApplicationCrypto applicationCrypto);
}
