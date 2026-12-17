package org.apollo.data.gateway.domain.service.system;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.system.IpAccessRuleService;
import org.apollo.data.gateway.domain.convert.system.IpAccessRuleConvert;
import org.apollo.data.gateway.domain.model.dto.system.IpAccessRuleDTO;
import org.apollo.data.gateway.domain.model.dto.system.IpAccessRuleSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.IpAccessRuleUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.IpAccessRuleVO;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.system.IpAccessRuleRepository;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.entity.system.IpAccessRule;
import org.apollo.data.gateway.infrastructure.utils.IpCidrValidator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * IP访问规则 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-29
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IpAccessRuleServiceImpl implements IpAccessRuleService {

    private final IpAccessRuleRepository ipAccessRuleRepository;
    private final ApplicationRepository applicationRepository;

    /**
     * 分页条件查询
     *
     * @param ipAccessRuleDto: IP访问规则DTO对象
     * @param page:            分页入参
     * @return Page<IpAccessRuleVO>
     * @author zhouxinlei
     * @since 2025-07-29
     */
    @Override
    public Page<IpAccessRuleVO> page(Page<IpAccessRule> page, IpAccessRuleDTO ipAccessRuleDto) {
        queryPageCheck(ipAccessRuleDto);
        IpAccessRule ipAccessRule = convertPageQueryIpAccessRule(ipAccessRuleDto);
        QueryWrapper<IpAccessRule> queryWrapper = new QueryWrapper<>(ipAccessRule);
        buildPageQueryWrapper(ipAccessRule, queryWrapper);
        Page<IpAccessRule> ipAccessRulePage = ipAccessRuleRepository.page(page, queryWrapper);
        return assignment(convertIpAccessRuleVoPage(ipAccessRulePage));
    }

    /**
     * 分页条件检查
     *
     * @param ipAccessRuleDto: IP访问规则DTO对象
     * @author zhouxinlei
     * @since 2025-07-29
     */
    private void queryPageCheck(IpAccessRuleDTO ipAccessRuleDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param ipAccessRuleDto: IP访问规则DTO对象
     * @return IpAccessRule
     * @author zhouxinlei
     * @since 2025-07-29
     */
    private IpAccessRule convertPageQueryIpAccessRule(IpAccessRuleDTO ipAccessRuleDto) {
        return IpAccessRuleConvert.INSTANCE.convertIpAccessRule(ipAccessRuleDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param ipAccessRule: IP访问规则
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-07-29
     */
    private void buildPageQueryWrapper(IpAccessRule ipAccessRule, QueryWrapper<IpAccessRule> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param ipAccessRuleVOPage: 分页显示VO
     * @return Page<IpAccessRule>
     * @author zhouxinlei
     * @since 2025-07-29
     */
    private Page<IpAccessRuleVO> assignment(Page<IpAccessRuleVO> ipAccessRuleVOPage) {
        ipAccessRuleVOPage.getRecords().forEach(ipAccessRuleVO -> {
        });
        return ipAccessRuleVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<IpAccessRule>
     * @author zhouxinlei
     * @since 2025-07-29
     */
    private Page<IpAccessRuleVO> convertIpAccessRuleVoPage(Page<IpAccessRule> page) {
        return IpAccessRuleConvert.INSTANCE.convertIpAccessRuleVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param ipAccessRuleDto: IP访问规则DTO对象
     * @return List<IpAccessRuleVO>
     * @author zhouxinlei
     * @since 2025-07-29
     */
    @Override
    public List<IpAccessRuleVO> list(IpAccessRuleDTO ipAccessRuleDto) {
        queryListCheck(ipAccessRuleDto);
        IpAccessRule ipAccessRule = convertIpAccessRuleListQuery(ipAccessRuleDto);
        QueryWrapper<IpAccessRule> queryWrapper = new QueryWrapper<>(ipAccessRule);
        buildListQueryWrapper(ipAccessRule, queryWrapper);
        List<IpAccessRule> ipAccessRuleList = ipAccessRuleRepository.list(queryWrapper);
        List<IpAccessRuleVO> ipAccessRuleVoList = convertIpAccessRuleVoList(ipAccessRuleList);
        return assignment(ipAccessRuleVoList);
    }

    /**
     * 集合条件检查
     *
     * @param ipAccessRuleDto: IP访问规则DTO对象
     * @author zhouxinlei
     * @since 2025-07-29
     */
    private void queryListCheck(IpAccessRuleDTO ipAccessRuleDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param ipAccessRuleDto: IP访问规则DTO对象
     * @return Page<IpAccessRule>
     * @author zhouxinlei
     * @since 2025-07-29
     */
    private IpAccessRule convertIpAccessRuleListQuery(IpAccessRuleDTO ipAccessRuleDto) {
        return IpAccessRuleConvert.INSTANCE.convertIpAccessRule(ipAccessRuleDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param ipAccessRule: IP访问规则
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-07-29
     */
    private void buildListQueryWrapper(IpAccessRule ipAccessRule, QueryWrapper<IpAccessRule> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param ipAccessRuleList: IP访问规则列表
     * @return List<IpAccessRuleVO>
     * @author zhouxinlei
     * @since 2025-07-29
     */
    public List<IpAccessRuleVO> convertIpAccessRuleVoList(List<IpAccessRule> ipAccessRuleList) {
        return IpAccessRuleConvert.INSTANCE.convertIpAccessRuleVoList(ipAccessRuleList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param ipAccessRuleVoList: IP访问规则VO列表
     * @return List<IpAccessRule>
     * @author zhouxinlei
     * @since 2025-07-29
     */
    private List<IpAccessRuleVO> assignment(List<IpAccessRuleVO> ipAccessRuleVoList) {
        ipAccessRuleVoList.forEach(ipAccessRuleVO -> {
        });
        return ipAccessRuleVoList;
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return IpAccessRuleVO
     * @author zhouxinlei
     * @since 2025-07-29
     */
    @Override
    public IpAccessRuleVO getById(Long id) {
        IpAccessRule ipAccessRule = ipAccessRuleRepository.getById(id);
        IpAccessRuleVO ipAccessRuleVo = convertIpAccessRuleVo(ipAccessRule);
        return assignment(ipAccessRuleVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param ipAccessRule: IP访问规则
     * @return IpAccessRuleVO
     * @author zhouxinlei
     * @since 2025-07-29
     */
    private IpAccessRuleVO convertIpAccessRuleVo(IpAccessRule ipAccessRule) {
        return IpAccessRuleConvert.INSTANCE.convertIpAccessRuleVo(ipAccessRule);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param ipAccessRuleVO: IP访问规则VO
     * @return IpAccessRule
     * @author zhouxinlei
     * @since 2025-07-29
     */
    private IpAccessRuleVO assignment(IpAccessRuleVO ipAccessRuleVO) {
        return ipAccessRuleVO;
    }

    /**
     * 新增IP访问规则
     *
     * @param ipAccessRuleSaveDto IP访问规则新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-07-29
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(IpAccessRuleSaveDTO ipAccessRuleSaveDto) {
        saveCheck(ipAccessRuleSaveDto);
        IpAccessRule ipAccessRule = convertIpAccessRuleSaveModel(ipAccessRuleSaveDto);
        boolean saved = ipAccessRuleRepository.save(ipAccessRule);
        if (saved) {
            ipAccessRuleRepository.clearIpAccessRuleCache(ipAccessRuleSaveDto.getAppId());
        }
        return saved;
    }

    /**
     * 保存检查
     *
     * @param ipAccessRuleSaveDto: IP访问规则保存Dto
     * @author zhouxinlei
     * @since 2025-07-29
     */
    private void saveCheck(IpAccessRuleSaveDTO ipAccessRuleSaveDto) {
        checkCidrIpFormat(ipAccessRuleSaveDto.getCidrIp());
        long count = ipAccessRuleRepository.count(new LambdaQueryWrapper<IpAccessRule>()
                .eq(IpAccessRule::getAppId, ipAccessRuleSaveDto.getAppId())
                .eq(IpAccessRule::getCidrIp, ipAccessRuleSaveDto.getCidrIp()));
        ArgumentAssert.isTrue(count == 0, "IP网段（CIDR格式）/IP重复");
        Application application = applicationRepository.getByAppId(ipAccessRuleSaveDto.getAppId());
        ArgumentAssert.notNull(application, "应用不存在");
        ipAccessRuleSaveDto.setAppName(application.getAppName());
    }

    /**
     * 新增模型转换
     *
     * @param ipAccessRuleSaveDto: IP访问规则保存Dto
     * @return IpAccessRule
     * @author zhouxinlei
     * @since 2025-07-29
     */
    private IpAccessRule convertIpAccessRuleSaveModel(IpAccessRuleSaveDTO ipAccessRuleSaveDto) {
        return IpAccessRuleConvert.INSTANCE.convertIpAccessRule(ipAccessRuleSaveDto);
    }

    /**
     * 修改IP访问规则
     *
     * @param ipAccessRuleUpdateDto IP访问规则修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-07-29
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(IpAccessRuleUpdateDTO ipAccessRuleUpdateDto) {
        String appId = ipAccessRuleUpdateDto.getAppId();
        updateCheck(ipAccessRuleUpdateDto);
        IpAccessRule ipAccessRule = convertUpdateIpAccessRuleModel(ipAccessRuleUpdateDto);
        LambdaUpdateWrapper<IpAccessRule> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(ipAccessRule, lambdaUpdateWrapper);
        boolean updated = ipAccessRuleRepository.update(ipAccessRule, lambdaUpdateWrapper);
        if (updated) {
            ipAccessRuleRepository.clearIpAccessRuleCache(appId);
        }
        return updated;
    }

    /**
     * 更新检查
     *
     * @param ipAccessRuleUpdateDto: IP访问规则更新对象
     * @author zhouxinlei
     * @since 2025-07-29
     */
    private void updateCheck(IpAccessRuleUpdateDTO ipAccessRuleUpdateDto) {
        checkCidrIpFormat(ipAccessRuleUpdateDto.getCidrIp());
        long count = ipAccessRuleRepository.count(new LambdaQueryWrapper<IpAccessRule>()
                .ne(IpAccessRule::getId, ipAccessRuleUpdateDto.getId())
                .eq(IpAccessRule::getAppId, ipAccessRuleUpdateDto.getAppId())
                .eq(IpAccessRule::getCidrIp, ipAccessRuleUpdateDto.getCidrIp()));
        ArgumentAssert.isTrue(count == 0, "IP网段（CIDR格式）/IP重复");
        Application application = applicationRepository.getByAppId(ipAccessRuleUpdateDto.getAppId());
        ArgumentAssert.notNull(application, "应用不存在");
        ipAccessRuleUpdateDto.setAppName(application.getAppName());
    }

    /**
     * 校验 IP 网段/IP 的格式（IPv4/IPv6 精确地址或 CIDR 网段）。
     */
    private void checkCidrIpFormat(String cidrIp) {
        ArgumentAssert.isTrue(IpCidrValidator.isValidIpOrCidr(cidrIp), "IP网段（CIDR格式）/IP格式不正确");
    }

    /**
     * 构建修改条件
     *
     * @param ipAccessRule:  IP访问规则
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2025-07-29
     */
    private void buildUpdateWrapper(IpAccessRule ipAccessRule, LambdaUpdateWrapper<IpAccessRule> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(IpAccessRule::getId, ipAccessRule.getId());
    }

    /**
     * 修改模型转换
     *
     * @param ipAccessRuleUpdateDto: IP访问规则更新对象
     * @return IpAccessRule
     * @author zhouxinlei
     * @since 2025-07-29
     */
    public IpAccessRule convertUpdateIpAccessRuleModel(IpAccessRuleUpdateDTO ipAccessRuleUpdateDto) {
        ArgumentAssert.notNull(ipAccessRuleUpdateDto.getId(), "id不能为空");
        return IpAccessRuleConvert.INSTANCE.convertIpAccessRule(ipAccessRuleUpdateDto);
    }

    /**
     * 删除
     *
     * @param id: id
     * @return boolean
     * @author zhouxinlei
     * @since 2025-07-29
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        IpAccessRule ipAccessRule = ipAccessRuleRepository.getById(id);
        boolean removed = ipAccessRuleRepository.removeById(id);
        if (removed && ipAccessRule != null) {
            ipAccessRuleRepository.clearIpAccessRuleCache(ipAccessRule.getAppId());
        }
        return removed;
    }

    /**
     * Excel导入
     *
     * @param multipartFile: 文件
     * @return Integer
     * @author zhouxinlei
     * @since 2025-07-29
     */
    @Override
    public Integer importExcel(MultipartFile multipartFile) {
        return 0;
    }

    /**
     * Excel导出
     *
     * @param ipAccessRuleDto IP访问规则导出DTO
     * @param response        http response
     * @author zhouxinlei
     * @since 2025-07-29
     */
    @Override
    public void exportData(IpAccessRuleDTO ipAccessRuleDto, HttpServletResponse response) {

    }
}
