package org.apollo.data.gateway.domain.service.system;

import java.util.List;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.application.service.system.SmsTemplateService;
import org.apollo.data.gateway.domain.convert.SmsTemplateConvert;
import org.apollo.data.gateway.domain.model.dto.system.SmsTemplateDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsTemplateSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsTemplateUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.SmsTemplateVO;
import org.apollo.data.gateway.domain.repository.system.SmsConfigRepository;
import org.apollo.data.gateway.domain.repository.system.SmsTemplateRepository;
import org.apollo.data.gateway.infrastructure.entity.system.SmsConfig;
import org.apollo.data.gateway.infrastructure.entity.system.SmsTemplate;
import org.apollo.gateway.common.enums.SmsTemplateEnum;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * <p>
 * 短信模板配置 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 11:46:37
 * @see SmsTemplateService
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SmsTemplateServiceImpl implements SmsTemplateService {

    private final SmsTemplateRepository smsTemplateRepository;

    private final SmsConfigRepository smsConfigRepository;

    /**
     * 分页条件查询
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsTemplateDto 短信模板配置DTO对象
     * @param page 分页入参
     * @return 匹配条件的分页查询结果
     */
    @Override
    public Page<SmsTemplateVO> page(Page<SmsTemplate> page, SmsTemplateDTO smsTemplateDto) {
        queryPageCheck(smsTemplateDto);
        SmsTemplate smsTemplate = convertPageQuerySmsTemplate(smsTemplateDto);
        QueryWrapper<SmsTemplate> queryWrapper = new QueryWrapper<>(smsTemplate);
        buildPageQueryWrapper(smsTemplate, queryWrapper);
        Page<SmsTemplate> smsTemplatePage = smsTemplateRepository.page(page, queryWrapper);
        return assignment(convertSmsTemplateVoPage(smsTemplatePage));
    }

    /**
     * 分页条件检查
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsTemplateDto 短信模板配置DTO对象
     */
    private void queryPageCheck(SmsTemplateDTO smsTemplateDto) {

    }

    /**
     * 分页查询模型转换
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsTemplateDto 短信模板配置DTO对象
     * @return 转换后的SmsTemplate 对象
     */
    private SmsTemplate convertPageQuerySmsTemplate(SmsTemplateDTO smsTemplateDto) {
        return SmsTemplateConvert.INSTANCE.convertSmsTemplate(smsTemplateDto);
    }

    /**
     * 构建分页查询条件
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsTemplate 短信模板配置
     * @param queryWrapper 查询Wrapper
     */
    private void buildPageQueryWrapper(SmsTemplate smsTemplate, QueryWrapper<SmsTemplate> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsTemplateVOPage 分页显示VO
     * @return 完成字段补充后的分页记录
     */
    private Page<SmsTemplateVO> assignment(Page<SmsTemplateVO> smsTemplateVOPage) {
        smsTemplateVOPage.getRecords().forEach(smsTemplateVO -> {
        });
        return smsTemplateVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param page 分页显示VO
     * @return 转换后的Page<SmsTemplateVO> 对象
     */
    private Page<SmsTemplateVO> convertSmsTemplateVoPage(Page<SmsTemplate> page) {
        return SmsTemplateConvert.INSTANCE.convertSmsTemplateVoPage(page);
    }

    /**
     * 集合条件查询
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsTemplateDto 短信模板配置DTO对象
     * @return 匹配条件的记录列表
     */
    @Override
    public List<SmsTemplateVO> list(SmsTemplateDTO smsTemplateDto) {
        queryListCheck(smsTemplateDto);
        SmsTemplate smsTemplate = convertSmsTemplateListQuery(smsTemplateDto);
        QueryWrapper<SmsTemplate> queryWrapper = new QueryWrapper<>(smsTemplate);
        buildListQueryWrapper(smsTemplate, queryWrapper);
        List<SmsTemplate> smsTemplateList = smsTemplateRepository.list(queryWrapper);
        List<SmsTemplateVO> smsTemplateVoList = convertSmsTemplateVoList(smsTemplateList);
        return assignment(smsTemplateVoList);
    }

    /**
     * 集合条件检查
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsTemplateDto 短信模板配置DTO对象
     */
    private void queryListCheck(SmsTemplateDTO smsTemplateDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsTemplateDto 短信模板配置DTO对象
     * @return 转换后的SmsTemplate 对象
     */
    private SmsTemplate convertSmsTemplateListQuery(SmsTemplateDTO smsTemplateDto) {
        return SmsTemplateConvert.INSTANCE.convertSmsTemplate(smsTemplateDto);
    }

    /**
     * 构建列表查询条件
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsTemplate 短信模板配置
     * @param queryWrapper 查询Wrapper
     */
    private void buildListQueryWrapper(SmsTemplate smsTemplate, QueryWrapper<SmsTemplate> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsTemplateList 短信模板配置列表
     * @return 转换后的List<SmsTemplateVO> 对象
     */
    public List<SmsTemplateVO> convertSmsTemplateVoList(List<SmsTemplate> smsTemplateList) {
        return SmsTemplateConvert.INSTANCE.convertSmsTemplateVoList(smsTemplateList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsTemplateVoList 短信模板配置VO列表
     * @return 匹配条件的记录列表
     */
    private List<SmsTemplateVO> assignment(List<SmsTemplateVO> smsTemplateVoList) {
        smsTemplateVoList.forEach(smsTemplateVO -> {
        });
        return smsTemplateVoList;
    }

    /**
     * 单条条件查询
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param id 记录标识
     * @return 匹配条件的短信模板配置
     */
    @Override
    public SmsTemplateVO getById(Long id) {
        SmsTemplate smsTemplate = smsTemplateRepository.getById(id);
        SmsTemplateVO smsTemplateVo = convertSmsTemplateVo(smsTemplate);
        return assignment(smsTemplateVo);
    }

    /**
     * 详情显示模型转换
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsTemplate 短信模板配置
     * @return 转换后的SmsTemplateVO 对象
     */
    private SmsTemplateVO convertSmsTemplateVo(SmsTemplate smsTemplate) {
        return SmsTemplateConvert.INSTANCE.convertSmsTemplateVo(smsTemplate);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsTemplateVO 短信模板配置VO
     * @return 匹配条件的短信模板配置
     */
    private SmsTemplateVO assignment(SmsTemplateVO smsTemplateVO) {
        return smsTemplateVO;
    }

    /**
     * 新增短信模板配置
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsTemplateSaveDto 短信模板配置新增对象
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300,
            rollbackFor = Exception.class)
    public boolean save(SmsTemplateSaveDTO smsTemplateSaveDto) {
        saveCheck(smsTemplateSaveDto);
        SmsTemplate smsTemplate = convertSmsTemplateSaveModel(smsTemplateSaveDto);
        return smsTemplateRepository.save(smsTemplate);
    }

    /**
     * 保存检查
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsTemplateSaveDto 短信模板配置保存Dto
     */
    private void saveCheck(SmsTemplateSaveDTO smsTemplateSaveDto) {
        assertTemplateSaveRequest(smsTemplateSaveDto.getSmsConfigId(), smsTemplateSaveDto.getTemplateCode(), null);
    }

    /**
     * 新增模型转换
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsTemplateSaveDto 短信模板配置保存Dto
     * @return 转换后的SmsTemplate 对象
     */
    private SmsTemplate convertSmsTemplateSaveModel(SmsTemplateSaveDTO smsTemplateSaveDto) {
        return SmsTemplateConvert.INSTANCE.convertSmsTemplate(smsTemplateSaveDto);
    }

    /**
     * 修改短信模板配置
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsTemplateUpdateDto 短信模板配置修改Dto
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300,
            rollbackFor = Exception.class)
    public boolean updateById(SmsTemplateUpdateDTO smsTemplateUpdateDto) {
        updateCheck(smsTemplateUpdateDto);
        SmsTemplate smsTemplate = convertUpdateSmsTemplateModel(smsTemplateUpdateDto);
        LambdaUpdateWrapper<SmsTemplate> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(smsTemplate, lambdaUpdateWrapper);
        return smsTemplateRepository.update(smsTemplate, lambdaUpdateWrapper);
    }

    /**
     * 更新检查
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsTemplateUpdateDto 短信模板配置更新对象
     */
    private void updateCheck(SmsTemplateUpdateDTO smsTemplateUpdateDto) {
        ArgumentAssert.notNull(smsTemplateRepository.getById(smsTemplateUpdateDto.getId()), "短信模板不存在");
        assertTemplateSaveRequest(smsTemplateUpdateDto.getSmsConfigId(), smsTemplateUpdateDto.getTemplateCode(),
                smsTemplateUpdateDto.getId());
    }

    private void assertTemplateSaveRequest(Long smsConfigId, String templateCode, Long excludeId) {
        ArgumentAssert.notNull(
                smsConfigRepository
                    .getOne(Wrappers.<SmsConfig>lambdaQuery().eq(SmsConfig::getId, smsConfigId).last("FOR UPDATE")),
                "短信配置不存在");
        ArgumentAssert.notNull(SmsTemplateEnum.getByName(templateCode), "业务模板编码必须是SmsTemplateEnum枚举名");
        Long count = smsTemplateRepository.count(Wrappers.<SmsTemplate>lambdaQuery()
            .eq(SmsTemplate::getSmsConfigId, smsConfigId)
            .eq(SmsTemplate::getTemplateCode, templateCode)
            .ne(excludeId != null, SmsTemplate::getId, excludeId));
        ArgumentAssert.isTrue(count == 0, "同一短信配置下的模板编码已存在");
    }

    /**
     * 构建修改条件
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsTemplate 短信模板配置
     * @param updateWrapper 更新Wrapper
     */
    private void buildUpdateWrapper(SmsTemplate smsTemplate, LambdaUpdateWrapper<SmsTemplate> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(SmsTemplate::getId, smsTemplate.getId());
    }

    /**
     * 修改模型转换
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param smsTemplateUpdateDto 短信模板配置更新对象
     * @return 转换后的SmsTemplate 对象
     */
    public SmsTemplate convertUpdateSmsTemplateModel(SmsTemplateUpdateDTO smsTemplateUpdateDto) {
        ArgumentAssert.notNull(smsTemplateUpdateDto.getId(), "id不能为空");
        return SmsTemplateConvert.INSTANCE.convertSmsTemplate(smsTemplateUpdateDto);
    }

    /**
     * 删除
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param id 记录标识
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300,
            rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        return smsTemplateRepository.removeById(id);
    }

}
