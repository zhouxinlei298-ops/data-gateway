package org.apollo.data.gateway.domain.convert.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.system.IpAccessRuleDTO;
import org.apollo.data.gateway.domain.model.dto.system.IpAccessRuleSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.IpAccessRuleUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.IpAccessRuleExportVO;
import org.apollo.data.gateway.domain.model.vo.system.IpAccessRuleVO;
import org.apollo.data.gateway.infrastructure.entity.system.IpAccessRule;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * IP访问规则 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-29
 */
@Mapper
public interface IpAccessRuleConvert {

    IpAccessRuleConvert INSTANCE = Mappers.getMapper(IpAccessRuleConvert.class);

    /**
     * ipAccessRuleDto转换为IpAccessRule
     *
     * @param ipAccessRuleDto IP访问规则DTO对象
     * @return IpAccessRule
     */
    IpAccessRule convertIpAccessRule(IpAccessRuleDTO ipAccessRuleDto);

    /**
     * ipAccessRuleSaveDto转换为IpAccessRule
     *
     * @param ipAccessRuleSaveDto IP访问规则保存对象
     * @return IpAccessRule
     */
    IpAccessRule convertIpAccessRule(IpAccessRuleSaveDTO ipAccessRuleSaveDto);

    /**
     * ipAccessRuleUpdateDto转换为IpAccessRule
     *
     * @param ipAccessRuleUpdateDto IP访问规则更新对象
     * @return IpAccessRule
     */
    IpAccessRule convertIpAccessRule(IpAccessRuleUpdateDTO ipAccessRuleUpdateDto);

    /**
     * IpAccessRule转换为IpAccessRuleVO
     *
     * @param ipAccessRule IP访问规则DTO对象
     * @return IpAccessRuleVO
     */
    IpAccessRuleVO convertIpAccessRuleVo(IpAccessRule ipAccessRule);

    /**
     * ipAccessRule列表转换为IpAccessRuleVO列表
     *
     * @param ipAccessRuleList IP访问规则列表
     * @return List<IpAccessRuleVO>
     */
    List<IpAccessRuleVO> convertIpAccessRuleVoList(List<IpAccessRule> ipAccessRuleList);

    /**
     * IP访问规则分页对象转换为IpAccessRuleVO分页对象
     *
     * @param ipAccessRulePage IP访问规则分页对象
     * @return Page<IpAccessRuleVO>
     */
    Page<IpAccessRuleVO> convertIpAccessRuleVoPage(Page<IpAccessRule> ipAccessRulePage);

    /**
     * ipAccessRule列表转换为IpAccessRuleExportVO列表
     *
     * @param ipAccessRuleList IP访问规则列表
     * @return List<IpAccessRuleExportVO>
     */
    List<IpAccessRuleExportVO> convertIpAccessRuleExportVoList(List<IpAccessRule> ipAccessRuleList);
}
