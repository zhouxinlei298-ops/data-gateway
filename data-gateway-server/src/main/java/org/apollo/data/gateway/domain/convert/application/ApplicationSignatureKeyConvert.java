package org.apollo.data.gateway.domain.convert.application;

import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignatureKey;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationSignatureKeyVO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureKeySaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureKeyUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureKeyDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import java.util.List;

/**
 * <p>
 * 应用签名密钥 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-09-05 15:21:45
 */
@Mapper
public interface ApplicationSignatureKeyConvert {

    ApplicationSignatureKeyConvert INSTANCE = Mappers.getMapper(ApplicationSignatureKeyConvert.class);

    /**
     * applicationSignatureKeyDto转换为ApplicationSignatureKey
     *
     * @param applicationSignatureKeyDto 应用签名密钥DTO对象
     * @return ApplicationSignatureKey
     */
    ApplicationSignatureKey convertApplicationSignatureKey(ApplicationSignatureKeyDTO applicationSignatureKeyDto);

    /**
     * applicationSignatureKeySaveDto转换为ApplicationSignatureKey
     *
     * @param applicationSignatureKeySaveDto 应用签名密钥保存对象
     * @return ApplicationSignatureKey
     */
    ApplicationSignatureKey convertApplicationSignatureKey(ApplicationSignatureKeySaveDTO applicationSignatureKeySaveDto);

    /**
     * applicationSignatureKeyUpdateDto转换为ApplicationSignatureKey
     *
     * @param applicationSignatureKeyUpdateDto 应用签名密钥更新对象
     * @return ApplicationSignatureKey
     */
    ApplicationSignatureKey convertApplicationSignatureKey(ApplicationSignatureKeyUpdateDTO applicationSignatureKeyUpdateDto);

    /**
     * ApplicationSignatureKey转换为ApplicationSignatureKeyVO
     *
     * @param applicationSignatureKey 应用签名密钥DTO对象
     * @return ApplicationSignatureKeyVO
     */
    ApplicationSignatureKeyVO convertApplicationSignatureKeyVo(ApplicationSignatureKey applicationSignatureKey);

    /**
     * applicationSignatureKey列表转换为ApplicationSignatureKeyVO列表
     *
     * @param applicationSignatureKeyList 应用签名密钥列表
     * @return List<ApplicationSignatureKeyVO>
     */
    List<ApplicationSignatureKeyVO> convertApplicationSignatureKeyVoList(List<ApplicationSignatureKey> applicationSignatureKeyList);

    /**
     * 应用签名密钥分页对象转换为ApplicationSignatureKeyVO分页对象
     *
     * @param applicationSignatureKeyPage 应用签名密钥分页对象
     * @return Page<ApplicationSignatureKeyVO>
     */
    Page<ApplicationSignatureKeyVO> convertApplicationSignatureKeyVoPage(Page<ApplicationSignatureKey> applicationSignatureKeyPage);
}
