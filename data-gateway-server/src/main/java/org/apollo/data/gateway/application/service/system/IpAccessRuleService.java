package org.apollo.data.gateway.application.service.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletResponse;
import org.apollo.data.gateway.domain.model.dto.system.IpAccessRuleDTO;
import org.apollo.data.gateway.domain.model.dto.system.IpAccessRuleSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.IpAccessRuleUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.IpAccessRuleVO;
import org.apollo.data.gateway.infrastructure.entity.system.IpAccessRule;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * IP访问规则 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-29
 */
public interface IpAccessRuleService {


    /**
     * IP访问规则分页条件查询
     *
     * @param page             分页入参
     * @param ipAccessRuleDto: IP访问规则DTO分页查询对象
     * @return Page<IpAccessRuleVO>
     */
    Page<IpAccessRuleVO> page(Page<IpAccessRule> page, IpAccessRuleDTO ipAccessRuleDto);


    /**
     * IP访问规则集合条件查询
     *
     * @param ipAccessRuleDto: IP访问规则DTO查询对象
     * @return List<IpAccessRuleVO>
     */
    List<IpAccessRuleVO> list(IpAccessRuleDTO ipAccessRuleDto);


    /**
     * 根据id查询IP访问规则
     *
     * @param id id
     * @return IpAccessRuleVO
     */
    IpAccessRuleVO getById(Long id);

    /**
     * 新增IP访问规则
     *
     * @param ipAccessRuleSaveDto IP访问规则新增DTO
     * @return boolean
     */
    boolean save(IpAccessRuleSaveDTO ipAccessRuleSaveDto);


    /**
     * 修改IP访问规则
     *
     * @param ipAccessRuleUpdateDto IP访问规则修改DTO
     * @return boolean
     */
    boolean updateById(IpAccessRuleUpdateDTO ipAccessRuleUpdateDto);


    /**
     * 根据id删除IP访问规则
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
     * @param ipAccessRuleDto IP访问规则导出DTO
     * @param response        http response
     */
    void exportData(IpAccessRuleDTO ipAccessRuleDto, HttpServletResponse response);
}
