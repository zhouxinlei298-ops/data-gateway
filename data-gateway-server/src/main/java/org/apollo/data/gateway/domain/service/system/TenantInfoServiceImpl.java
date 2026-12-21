package org.apollo.data.gateway.domain.service.system;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.apollo.data.gateway.application.service.system.TenantInfoService;
import org.apollo.data.gateway.domain.convert.system.TenantInfoConvert;
import org.apollo.data.gateway.domain.model.dto.system.TenantInfoDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantInfoSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantInfoUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.TenantInfoVO;
import org.apollo.data.gateway.domain.repository.api.ApiHeaderRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRequestFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ApiResponseFieldRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationCryptoRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationSignatureRepository;
import org.apollo.data.gateway.domain.repository.application.EnvironmentVariableRepository;
import org.apollo.data.gateway.domain.repository.mapping.DataMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.system.IpAccessRuleRepository;
import org.apollo.data.gateway.domain.repository.system.PerformanceMetricRepository;
import org.apollo.data.gateway.domain.repository.system.TenantInfoRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.system.TenantAPI;
import org.apollo.data.gateway.infrastructure.entity.system.TenantInfo;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 * 租户信息 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TenantInfoServiceImpl implements TenantInfoService {

    private final TenantInfoRepository tenantInfoRepository;
    private final ApiRepository apiRepository;
    private final ApiHeaderRepository apiHeaderRepository;
    private final ApiRequestFieldRepository apiRequestFieldRepository;
    private final ApiResponseFieldRepository apiResponseFieldRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicationCryptoRepository applicationCryptoRepository;
    private final ApplicationSignatureRepository applicationSignatureRepository;
    private final DataMappingRepository dataMappingRepository;
    private final EnvironmentVariableRepository environmentVariableRepository;
    private final FieldMappingRepository fieldMappingRepository;
    private final IpAccessRuleRepository ipAccessRuleRepository;
    private final PerformanceMetricRepository performanceMetricRepository;
    private final TransformTaskRepository transformTaskRepository;

    /**
     * 分页条件查询
     *
     * @param tenantInfoDto: 租户信息DTO对象
     * @param page:          分页入参
     * @return Page<TenantInfoVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<TenantInfoVO> page(Page<TenantInfo> page, TenantInfoDTO tenantInfoDto) {
        queryPageCheck(tenantInfoDto);
        TenantInfo tenantInfo = convertPageQueryTenantInfo(tenantInfoDto);
        QueryWrapper<TenantInfo> queryWrapper = new QueryWrapper<>(tenantInfo);
        buildPageQueryWrapper(tenantInfo, queryWrapper);
        Page<TenantInfo> tenantInfoPage = tenantInfoRepository.page(page, queryWrapper);
        return assignment(convertTenantInfoVoPage(tenantInfoPage));
    }

    /**
     * 分页条件检查
     *
     * @param tenantInfoDto: 租户信息DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(TenantInfoDTO tenantInfoDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param tenantInfoDto: 租户信息DTO对象
     * @return TenantInfo
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private TenantInfo convertPageQueryTenantInfo(TenantInfoDTO tenantInfoDto) {
        return TenantInfoConvert.INSTANCE.convertTenantInfo(tenantInfoDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param tenantInfo:   租户信息
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(TenantInfo tenantInfo, QueryWrapper<TenantInfo> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param tenantInfoVOPage: 分页显示VO
     * @return Page<TenantInfo>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<TenantInfoVO> assignment(Page<TenantInfoVO> tenantInfoVOPage) {
        tenantInfoVOPage.getRecords().forEach(tenantInfoVO -> {
        });
        return tenantInfoVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<TenantInfo>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<TenantInfoVO> convertTenantInfoVoPage(Page<TenantInfo> page) {
        return TenantInfoConvert.INSTANCE.convertTenantInfoVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param tenantInfoDto: 租户信息DTO对象
     * @return List<TenantInfoVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public List<TenantInfoVO> list(TenantInfoDTO tenantInfoDto) {
        queryListCheck(tenantInfoDto);
        TenantInfo tenantInfo = convertTenantInfoListQuery(tenantInfoDto);
        QueryWrapper<TenantInfo> queryWrapper = new QueryWrapper<>(tenantInfo);
        buildListQueryWrapper(tenantInfo, queryWrapper);
        List<TenantInfo> tenantInfoList = tenantInfoRepository.list(queryWrapper);
        List<TenantInfoVO> tenantInfoVoList = convertTenantInfoVoList(tenantInfoList);
        return assignment(tenantInfoVoList);
    }

    /**
     * 集合条件检查
     *
     * @param tenantInfoDto: 租户信息DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(TenantInfoDTO tenantInfoDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param tenantInfoDto: 租户信息DTO对象
     * @return Page<TenantInfo>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private TenantInfo convertTenantInfoListQuery(TenantInfoDTO tenantInfoDto) {
        return TenantInfoConvert.INSTANCE.convertTenantInfo(tenantInfoDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param tenantInfo:   租户信息
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(TenantInfo tenantInfo, QueryWrapper<TenantInfo> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param tenantInfoList: 租户信息列表
     * @return List<TenantInfoVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<TenantInfoVO> convertTenantInfoVoList(List<TenantInfo> tenantInfoList) {
        return TenantInfoConvert.INSTANCE.convertTenantInfoVoList(tenantInfoList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param tenantInfoVoList: 租户信息VO列表
     * @return List<TenantInfo>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private List<TenantInfoVO> assignment(List<TenantInfoVO> tenantInfoVoList) {
        if (CollectionUtils.isNotEmpty(tenantInfoVoList)) {
            List<String> tenantIdList = tenantInfoVoList.stream().map(TenantInfoVO::getTenantId).collect(Collectors.toList());
            List<TenantAPI> tenantApiList = apiRepository.listByTenantIdList(tenantIdList);
            Map<String, Integer> tenantApiMap = tenantApiList.stream().collect(Collectors.toMap(TenantAPI::getTenantId, TenantAPI::getApiCount));
            tenantInfoVoList.forEach(tenantInfoVO -> tenantInfoVO.setApiCount(tenantApiMap.getOrDefault(tenantInfoVO.getTenantId(), 0)));
            return tenantInfoVoList;
        }
        return tenantInfoVoList;
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return TenantInfoVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public TenantInfoVO getById(Long id) {
        TenantInfo tenantInfo = tenantInfoRepository.getById(id);
        TenantInfoVO tenantInfoVo = convertTenantInfoVo(tenantInfo);
        return assignment(tenantInfoVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param tenantInfo: 租户信息
     * @return TenantInfoVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private TenantInfoVO convertTenantInfoVo(TenantInfo tenantInfo) {
        return TenantInfoConvert.INSTANCE.convertTenantInfoVo(tenantInfo);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param tenantInfoVO: 租户信息VO
     * @return TenantInfo
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private TenantInfoVO assignment(TenantInfoVO tenantInfoVO) {
        return tenantInfoVO;
    }

    @Override
    public TenantInfoVO getByTenantId(String tenantId) {
        TenantInfo tenantInfo = tenantInfoRepository.getByTenantId(tenantId);
        return TenantInfoConvert.INSTANCE.convertTenantInfoVo(tenantInfo);
    }

    /**
     * 新增租户信息
     *
     * @param tenantInfoSaveDto 租户信息新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(TenantInfoSaveDTO tenantInfoSaveDto) {
        saveCheck(tenantInfoSaveDto);
        TenantInfo tenantInfo = convertTenantInfoSaveModel(tenantInfoSaveDto);
        try {
            return tenantInfoRepository.save(tenantInfo);
        } catch (DuplicateKeyException e) {
            // 数据库唯一索引uk_tenant_info_tenant_id并发兜底：应用层count校验与INSERT之间存在竞态，冲突时转为友好提示
            log.warn("租户创建命中唯一索引冲突，tenantId={}", tenantInfoSaveDto.getTenantId(), e);
            ArgumentAssert.isTrue(false, "租户ID【{}】已存在，不允许重复创建", tenantInfoSaveDto.getTenantId());
            return false;
        }
    }

    /**
     * 保存检查
     *
     * @param tenantInfoSaveDto: 租户信息保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(TenantInfoSaveDTO tenantInfoSaveDto) {
        // 规范化入参：去除首尾空白后回写，防止“ prod”这类输入绕过唯一性校验后产生第二个同名租户ID
        String tenantId = StringUtils.trim(tenantInfoSaveDto.getTenantId());
        ArgumentAssert.notEmpty(tenantId, "租户ID不能为空");
        String name = StringUtils.trim(tenantInfoSaveDto.getName());
        ArgumentAssert.notEmpty(name, "租户名称不能为空");
        tenantInfoSaveDto.setTenantId(tenantId);
        tenantInfoSaveDto.setName(name);
        // 租户ID全局唯一校验：重名租户ID会在删除时按tenantId级联误删生产数据，创建阶段必须拦截
        long count = tenantInfoRepository.count(new LambdaQueryWrapper<TenantInfo>()
                .eq(TenantInfo::getTenantId, tenantId));
        ArgumentAssert.isTrue(count == 0, "租户ID【{}】已存在，不允许重复创建", tenantId);
    }

    /**
     * 新增模型转换
     *
     * @param tenantInfoSaveDto: 租户信息保存Dto
     * @return TenantInfo
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private TenantInfo convertTenantInfoSaveModel(TenantInfoSaveDTO tenantInfoSaveDto) {
        return TenantInfoConvert.INSTANCE.convertTenantInfo(tenantInfoSaveDto);
    }

    /**
     * 修改租户信息
     *
     * @param tenantInfoUpdateDto 租户信息修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(TenantInfoUpdateDTO tenantInfoUpdateDto) {
        updateCheck(tenantInfoUpdateDto);
        TenantInfo tenantInfo = convertUpdateTenantInfoModel(tenantInfoUpdateDto);
        LambdaUpdateWrapper<TenantInfo> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(tenantInfo, lambdaUpdateWrapper);
        return tenantInfoRepository.update(tenantInfo, lambdaUpdateWrapper);
    }

    /**
     * 更新检查
     *
     * @param tenantInfoUpdateDto: 租户信息更新对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(TenantInfoUpdateDTO tenantInfoUpdateDto) {
        Long id = tenantInfoUpdateDto.getId();
        ArgumentAssert.notNull(id, "id不能为空");
        TenantInfo tenantInfo = tenantInfoRepository.getById(id);
        ArgumentAssert.notNull(tenantInfo, "租户信息不存在");
        String tenantId = StringUtils.trim(tenantInfoUpdateDto.getTenantId());
        if (StringUtils.isEmpty(tenantId)) {
            // tenantId为空表示本次不修改租户ID，MyBatis Plus默认不更新空字段
            return;
        }
        // 租户ID是全链路数据关联键：级联业务数据、登录上下文、签名配置均按tenantId关联，变更会导致数据失联，禁止修改
        ArgumentAssert.isTrue(Strings.CS.equals(tenantInfo.getTenantId(), tenantId), "租户ID不允许修改");
        // 校验通过后不回写DTO：转换出的实体tenantId保持null，MyBatis Plus按非空策略跳过tenant_id列，避免同值回写
    }

    /**
     * 构建修改条件
     *
     * @param tenantInfo:    租户信息
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(TenantInfo tenantInfo, LambdaUpdateWrapper<TenantInfo> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(TenantInfo::getId, tenantInfo.getId());
    }

    /**
     * 修改模型转换
     *
     * @param tenantInfoUpdateDto: 租户信息更新对象
     * @return TenantInfo
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public TenantInfo convertUpdateTenantInfoModel(TenantInfoUpdateDTO tenantInfoUpdateDto) {
        ArgumentAssert.notNull(tenantInfoUpdateDto.getId(), "id不能为空");
        TenantInfo tenantInfo = TenantInfoConvert.INSTANCE.convertTenantInfo(tenantInfoUpdateDto);
        // 租户ID不参与修改：实体tenantId置null，MyBatis Plus按非空策略跳过tenant_id列，避免DTO原值被回写
        tenantInfo.setTenantId(null);
        return tenantInfo;
    }

    /**
     * 删除
     *
     * @param id: id
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        TenantInfo tenantInfo = tenantInfoRepository.getById(id);
        ArgumentAssert.notNull(tenantInfo, "租户信息不存在");
        String tenantId = tenantInfo.getTenantId();
        // MASTER 是登录初始化与租户目录的保底租户：删除后全部管理请求将因上下文校验失败而瘫痪，必须硬拦截
        ArgumentAssert.isTrue(!Strings.CS.equals(tenantId, "master"), "MASTER 租户不允许删除");
        // 删除兜底防线：同一租户ID存在多条记录说明历史数据已脏，按tenantId级联删除会连带清空其他租户的生产数据，必须先人工处理
        long duplicateCount = tenantInfoRepository.count(new LambdaQueryWrapper<TenantInfo>()
                .eq(TenantInfo::getTenantId, tenantId));
        ArgumentAssert.isTrue(duplicateCount == 1,
                "租户ID【{}】存在{}条重复记录，为避免误删生产数据已阻止删除，请先人工处理重复租户", tenantId, duplicateCount);
        apiHeaderRepository.deleteByTenantId(tenantId);
        apiRequestFieldRepository.deleteByTenantId(tenantId);
        apiResponseFieldRepository.deleteByTenantId(tenantId);
        apiRepository.deleteByTenantId(tenantId);
        applicationRepository.deleteByTenantId(tenantId);
        applicationCryptoRepository.deleteByTenantId(tenantId);
        applicationSignatureRepository.deleteByTenantId(tenantId);
        dataMappingRepository.deleteByTenantId(tenantId);
        environmentVariableRepository.deleteByTenantId(tenantId);
        fieldMappingRepository.deleteByTenantId(tenantId);
        ipAccessRuleRepository.deleteByTenantId(tenantId);
        performanceMetricRepository.deleteByTenantId(tenantId);
        transformTaskRepository.deleteByTenantId(tenantId);
        return tenantInfoRepository.deleteByTenantId(tenantId);
    }

}

