package org.apollo.data.gateway.domain.service.system;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.application.service.system.TenantSmsConfigService;
import org.apollo.data.gateway.domain.convert.TenantSmsConfigConvert;
import org.apollo.data.gateway.domain.model.dto.system.TenantSmsConfigDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantSmsConfigSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantSmsConfigUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.TenantSmsConfigVO;
import org.apollo.data.gateway.domain.repository.system.SmsConfigRepository;
import org.apollo.data.gateway.domain.repository.system.TenantSmsConfigRepository;
import org.apollo.data.gateway.infrastructure.entity.system.SmsConfig;
import org.apollo.data.gateway.infrastructure.entity.system.TenantInfo;
import org.apollo.data.gateway.infrastructure.entity.system.TenantSmsConfig;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * <p>
 * 租户短信配置挂载 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 11:46:37
 * @see TenantSmsConfigService
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TenantSmsConfigServiceImpl implements TenantSmsConfigService {

    private final TenantSmsConfigRepository tenantSmsConfigRepository;

    private final SmsConfigRepository smsConfigRepository;

    private final org.apollo.data.gateway.domain.repository.system.TenantInfoRepository tenantInfoRepository;

    /**
     * 分页条件查询
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param tenantSmsConfigDto 租户短信配置挂载DTO对象
     * @param page 分页入参
     * @return 匹配条件的分页查询结果
     */
    @Override
    public Page<TenantSmsConfigVO> page(Page<TenantSmsConfig> page, TenantSmsConfigDTO tenantSmsConfigDto) {
        queryPageCheck(tenantSmsConfigDto);
        TenantSmsConfig tenantSmsConfig = convertPageQueryTenantSmsConfig(tenantSmsConfigDto);
        QueryWrapper<TenantSmsConfig> queryWrapper = new QueryWrapper<>(tenantSmsConfig);
        buildPageQueryWrapper(tenantSmsConfig, queryWrapper);
        Page<TenantSmsConfig> tenantSmsConfigPage = tenantSmsConfigRepository.page(page, queryWrapper);
        return assignment(convertTenantSmsConfigVoPage(tenantSmsConfigPage));
    }

    /**
     * 分页条件检查
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param tenantSmsConfigDto 租户短信配置挂载DTO对象
     */
    private void queryPageCheck(TenantSmsConfigDTO tenantSmsConfigDto) {

    }

    /**
     * 分页查询模型转换
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param tenantSmsConfigDto 租户短信配置挂载DTO对象
     * @return 转换后的TenantSmsConfig 对象
     */
    private TenantSmsConfig convertPageQueryTenantSmsConfig(TenantSmsConfigDTO tenantSmsConfigDto) {
        return TenantSmsConfigConvert.INSTANCE.convertTenantSmsConfig(tenantSmsConfigDto);
    }

    /**
     * 构建分页查询条件
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param tenantSmsConfig 租户短信配置挂载
     * @param queryWrapper 查询Wrapper
     */
    private void buildPageQueryWrapper(TenantSmsConfig tenantSmsConfig, QueryWrapper<TenantSmsConfig> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param tenantSmsConfigVOPage 分页显示VO
     * @return 完成字段补充后的分页记录
     */
    private Page<TenantSmsConfigVO> assignment(Page<TenantSmsConfigVO> tenantSmsConfigVOPage) {
        fillDisplayNames(tenantSmsConfigVOPage.getRecords());
        return tenantSmsConfigVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param page 分页显示VO
     * @return 转换后的Page<TenantSmsConfigVO> 对象
     */
    private Page<TenantSmsConfigVO> convertTenantSmsConfigVoPage(Page<TenantSmsConfig> page) {
        return TenantSmsConfigConvert.INSTANCE.convertTenantSmsConfigVoPage(page);
    }

    /**
     * 集合条件查询
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param tenantSmsConfigDto 租户短信配置挂载DTO对象
     * @return 匹配条件的记录列表
     */
    @Override
    public List<TenantSmsConfigVO> list(TenantSmsConfigDTO tenantSmsConfigDto) {
        queryListCheck(tenantSmsConfigDto);
        TenantSmsConfig tenantSmsConfig = convertTenantSmsConfigListQuery(tenantSmsConfigDto);
        QueryWrapper<TenantSmsConfig> queryWrapper = new QueryWrapper<>(tenantSmsConfig);
        buildListQueryWrapper(tenantSmsConfig, queryWrapper);
        List<TenantSmsConfig> tenantSmsConfigList = tenantSmsConfigRepository.list(queryWrapper);
        List<TenantSmsConfigVO> tenantSmsConfigVoList = convertTenantSmsConfigVoList(tenantSmsConfigList);
        return assignment(tenantSmsConfigVoList);
    }

    /**
     * 集合条件检查
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param tenantSmsConfigDto 租户短信配置挂载DTO对象
     */
    private void queryListCheck(TenantSmsConfigDTO tenantSmsConfigDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param tenantSmsConfigDto 租户短信配置挂载DTO对象
     * @return 转换后的TenantSmsConfig 对象
     */
    private TenantSmsConfig convertTenantSmsConfigListQuery(TenantSmsConfigDTO tenantSmsConfigDto) {
        return TenantSmsConfigConvert.INSTANCE.convertTenantSmsConfig(tenantSmsConfigDto);
    }

    /**
     * 构建列表查询条件
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param tenantSmsConfig 租户短信配置挂载
     * @param queryWrapper 查询Wrapper
     */
    private void buildListQueryWrapper(TenantSmsConfig tenantSmsConfig, QueryWrapper<TenantSmsConfig> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param tenantSmsConfigList 租户短信配置挂载列表
     * @return 转换后的List<TenantSmsConfigVO> 对象
     */
    public List<TenantSmsConfigVO> convertTenantSmsConfigVoList(List<TenantSmsConfig> tenantSmsConfigList) {
        return TenantSmsConfigConvert.INSTANCE.convertTenantSmsConfigVoList(tenantSmsConfigList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param tenantSmsConfigVoList 租户短信配置挂载VO列表
     * @return 匹配条件的记录列表
     */
    private List<TenantSmsConfigVO> assignment(List<TenantSmsConfigVO> tenantSmsConfigVoList) {
        fillDisplayNames(tenantSmsConfigVoList);
        return tenantSmsConfigVoList;
    }

    /**
     * 单条条件查询
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param id 记录标识
     * @return 匹配条件的租户短信挂载
     */
    @Override
    public TenantSmsConfigVO getById(Long id) {
        TenantSmsConfig tenantSmsConfig = tenantSmsConfigRepository.getById(id);
        TenantSmsConfigVO tenantSmsConfigVo = convertTenantSmsConfigVo(tenantSmsConfig);
        return assignment(tenantSmsConfigVo);
    }

    /**
     * 详情显示模型转换
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param tenantSmsConfig 租户短信配置挂载
     * @return 转换后的TenantSmsConfigVO 对象
     */
    private TenantSmsConfigVO convertTenantSmsConfigVo(TenantSmsConfig tenantSmsConfig) {
        return TenantSmsConfigConvert.INSTANCE.convertTenantSmsConfigVo(tenantSmsConfig);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param tenantSmsConfigVO 租户短信配置挂载VO
     * @return 匹配条件的租户短信挂载
     */
    private TenantSmsConfigVO assignment(TenantSmsConfigVO tenantSmsConfigVO) {
        if (tenantSmsConfigVO == null) {
            return null;
        }
        fillDisplayNames(List.of(tenantSmsConfigVO));
        return tenantSmsConfigVO;
    }

    /**
     * 批量补充展示名称，避免列表逐行查询租户与短信配置。
     *
     * @param records 待增强的租户短信挂载记录
     */
    private void fillDisplayNames(Collection<TenantSmsConfigVO> records) {
        if (records.isEmpty()) {
            return;
        }
        Set<String> tenantIds = records.stream()
                .map(TenantSmsConfigVO::getTenantId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> smsConfigIds = records.stream()
                .map(TenantSmsConfigVO::getSmsConfigId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<String, String> tenantNames = tenantIds.isEmpty() ? Map.of()
                : tenantInfoRepository.list(new LambdaQueryWrapper<TenantInfo>()
                        .in(TenantInfo::getTenantId, tenantIds)).stream()
                        .filter(tenant -> tenant.getTenantId() != null && tenant.getName() != null)
                        .collect(Collectors.toMap(TenantInfo::getTenantId, TenantInfo::getName,
                                (left, right) -> left));
        Map<Long, String> smsConfigNames = smsConfigIds.isEmpty() ? Map.of()
                : smsConfigRepository.listByIds(smsConfigIds).stream()
                        .filter(config -> config.getId() != null && config.getConfigName() != null)
                        .collect(Collectors.toMap(SmsConfig::getId, SmsConfig::getConfigName,
                                (left, right) -> left));
        records.forEach(record -> {
            record.setTenantName(tenantNames.get(record.getTenantId()));
            record.setSmsConfigName(smsConfigNames.get(record.getSmsConfigId()));
        });
    }

    /**
     * 新增租户短信配置挂载
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param tenantSmsConfigSaveDto 租户短信配置挂载新增对象
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300,
            rollbackFor = Exception.class)
    public boolean save(TenantSmsConfigSaveDTO tenantSmsConfigSaveDto) {
        saveCheck(tenantSmsConfigSaveDto);
        TenantSmsConfig tenantSmsConfig = convertTenantSmsConfigSaveModel(tenantSmsConfigSaveDto);
        if (Boolean.TRUE.equals(tenantSmsConfig.getIsDefault())) {
            clearDefault(tenantSmsConfig.getTenantId(), null);
        }
        tenantSmsConfig.setId(null);
        tenantSmsConfig.setMountedAt(java.time.LocalDateTime.now());
        boolean saved = tenantSmsConfigRepository.save(tenantSmsConfig);
        ArgumentAssert.isTrue(saved, "租户短信挂载保存失败");
        return true;
    }

    /**
     * 保存检查
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param tenantSmsConfigSaveDto 租户短信配置挂载保存Dto
     */
    private void saveCheck(TenantSmsConfigSaveDTO tenantSmsConfigSaveDto) {
        assertMountRequest(tenantSmsConfigSaveDto.getTenantId(), tenantSmsConfigSaveDto.getSmsConfigId(), null);
    }

    /**
     * 新增模型转换
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param tenantSmsConfigSaveDto 租户短信配置挂载保存Dto
     * @return 转换后的TenantSmsConfig 对象
     */
    private TenantSmsConfig convertTenantSmsConfigSaveModel(TenantSmsConfigSaveDTO tenantSmsConfigSaveDto) {
        return TenantSmsConfigConvert.INSTANCE.convertTenantSmsConfig(tenantSmsConfigSaveDto);
    }

    /**
     * 修改租户短信配置挂载
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param tenantSmsConfigUpdateDto 租户短信配置挂载修改Dto
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300,
            rollbackFor = Exception.class)
    public boolean updateById(TenantSmsConfigUpdateDTO tenantSmsConfigUpdateDto) {
        updateCheck(tenantSmsConfigUpdateDto);
        TenantSmsConfig tenantSmsConfig = convertUpdateTenantSmsConfigModel(tenantSmsConfigUpdateDto);
        if (Boolean.TRUE.equals(tenantSmsConfig.getIsDefault())) {
            clearDefault(tenantSmsConfig.getTenantId(), tenantSmsConfig.getId());
        }
        LambdaUpdateWrapper<TenantSmsConfig> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(tenantSmsConfig, lambdaUpdateWrapper);
        boolean updated = tenantSmsConfigRepository.update(tenantSmsConfig, lambdaUpdateWrapper);
        ArgumentAssert.isTrue(updated, "租户短信挂载更新失败");
        return true;
    }

    /**
     * 更新检查
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param tenantSmsConfigUpdateDto 租户短信配置挂载更新对象
     */
    private void updateCheck(TenantSmsConfigUpdateDTO tenantSmsConfigUpdateDto) {
        TenantSmsConfig existing = tenantSmsConfigRepository.getById(tenantSmsConfigUpdateDto.getId());
        ArgumentAssert.notNull(existing, "租户短信挂载不存在");
        ArgumentAssert.isTrue(existing.getTenantId().equals(tenantSmsConfigUpdateDto.getTenantId()),
                "挂载所属租户不可修改，请删除后重新挂载");
        assertMountRequest(tenantSmsConfigUpdateDto.getTenantId(), tenantSmsConfigUpdateDto.getSmsConfigId(),
                tenantSmsConfigUpdateDto.getId());
    }

    private void assertMountRequest(String tenantId, Long smsConfigId, Long excludeId) {
        ArgumentAssert.notEmpty(tenantId, "租户ID不能为空");
        ArgumentAssert.notNull(tenantInfoRepository
            .getOne(Wrappers.<org.apollo.data.gateway.infrastructure.entity.system.TenantInfo>lambdaQuery()
                .eq(org.apollo.data.gateway.infrastructure.entity.system.TenantInfo::getTenantId, tenantId)
                .last("FOR UPDATE")), "租户不存在");
        ArgumentAssert.notNull(
                smsConfigRepository
                    .getOne(Wrappers.<SmsConfig>lambdaQuery().eq(SmsConfig::getId, smsConfigId).last("FOR UPDATE")),
                "短信配置不存在");
        Long count = tenantSmsConfigRepository.count(Wrappers.<TenantSmsConfig>lambdaQuery()
            .eq(TenantSmsConfig::getTenantId, tenantId)
            .eq(TenantSmsConfig::getSmsConfigId, smsConfigId)
            .ne(excludeId != null, TenantSmsConfig::getId, excludeId));
        ArgumentAssert.isTrue(count == 0, "同一租户下的短信配置已挂载");
    }

    private void clearDefault(String tenantId, Long excludeId) {
        tenantSmsConfigRepository.update(Wrappers.<TenantSmsConfig>lambdaUpdate()
            .eq(TenantSmsConfig::getTenantId, tenantId)
            .eq(TenantSmsConfig::getIsDefault, true)
            .ne(excludeId != null, TenantSmsConfig::getId, excludeId)
            .set(TenantSmsConfig::getIsDefault, false));
    }

    /**
     * 构建修改条件
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param tenantSmsConfig 租户短信配置挂载
     * @param updateWrapper 更新Wrapper
     */
    private void buildUpdateWrapper(TenantSmsConfig tenantSmsConfig,
            LambdaUpdateWrapper<TenantSmsConfig> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(TenantSmsConfig::getId, tenantSmsConfig.getId())
            .eq(TenantSmsConfig::getTenantId, tenantSmsConfig.getTenantId());
    }

    /**
     * 修改模型转换
     *
     * @author zhouxinlei
     * @since 2026-10-20 11:46:37
     * @param tenantSmsConfigUpdateDto 租户短信配置挂载更新对象
     * @return 转换后的TenantSmsConfig 对象
     */
    public TenantSmsConfig convertUpdateTenantSmsConfigModel(TenantSmsConfigUpdateDTO tenantSmsConfigUpdateDto) {
        ArgumentAssert.notNull(tenantSmsConfigUpdateDto.getId(), "id不能为空");
        return TenantSmsConfigConvert.INSTANCE.convertTenantSmsConfig(tenantSmsConfigUpdateDto);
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
        return tenantSmsConfigRepository.removeById(id);
    }

}
