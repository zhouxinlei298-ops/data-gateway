package org.apollo.data.gateway.domain.service.system;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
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
import org.phoenix.core.support.ArgumentAssert;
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
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean save(TenantInfoSaveDTO tenantInfoSaveDto) {
        saveCheck(tenantInfoSaveDto);
        TenantInfo tenantInfo = convertTenantInfoSaveModel(tenantInfoSaveDto);
        return tenantInfoRepository.save(tenantInfo);
    }

    /**
     * 保存检查
     *
     * @param tenantInfoSaveDto: 租户信息保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(TenantInfoSaveDTO tenantInfoSaveDto) {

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
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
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
        return TenantInfoConvert.INSTANCE.convertTenantInfo(tenantInfoUpdateDto);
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
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        TenantInfo tenantInfo = tenantInfoRepository.getById(id);
        ArgumentAssert.notNull(tenantInfo, "租户信息不存在");
        String tenantId = tenantInfo.getTenantId();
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

