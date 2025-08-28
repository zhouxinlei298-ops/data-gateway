package org.apollo.data.gateway.domain.service.application;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.application.ApplicationSignatureService;
import org.apollo.data.gateway.domain.convert.application.ApplicationSignatureConvert;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationSignatureVO;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationSignatureRepository;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignature;
import org.phoenix.core.context.RequestLocalContextHolder;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * <p>
 * 应用签名配置 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApplicationSignatureServiceImpl implements ApplicationSignatureService {

    private final ApplicationSignatureRepository applicationSignatureRepository;
    private final ApplicationRepository applicationRepository;

    /**
     * 分页条件查询
     *
     * @param applicationSignatureDto: 应用签名配置DTO对象
     * @param page:                    分页入参
     * @return Page<ApplicationSignatureVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<ApplicationSignatureVO> page(Page<ApplicationSignature> page, ApplicationSignatureDTO applicationSignatureDto) {
        queryPageCheck(applicationSignatureDto);
        ApplicationSignature applicationSignature = convertPageQueryApplicationSignature(applicationSignatureDto);
        QueryWrapper<ApplicationSignature> queryWrapper = new QueryWrapper<>(applicationSignature);
        buildPageQueryWrapper(applicationSignature, queryWrapper);
        Page<ApplicationSignature> applicationSignaturePage = applicationSignatureRepository.page(page, queryWrapper);
        return assignment(convertApplicationSignatureVoPage(applicationSignaturePage));
    }

    /**
     * 分页条件检查
     *
     * @param applicationSignatureDto: 应用签名配置DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(ApplicationSignatureDTO applicationSignatureDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param applicationSignatureDto: 应用签名配置DTO对象
     * @return ApplicationSignature
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApplicationSignature convertPageQueryApplicationSignature(ApplicationSignatureDTO applicationSignatureDto) {
        return ApplicationSignatureConvert.INSTANCE.convertApplicationSignature(applicationSignatureDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param applicationSignature: 应用签名配置
     * @param queryWrapper:         查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(ApplicationSignature applicationSignature, QueryWrapper<ApplicationSignature> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param applicationSignatureVOPage: 分页显示VO
     * @return Page<ApplicationSignature>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApplicationSignatureVO> assignment(Page<ApplicationSignatureVO> applicationSignatureVOPage) {
        applicationSignatureVOPage.getRecords().forEach(applicationSignatureVO -> {
        });
        return applicationSignatureVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<ApplicationSignature>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApplicationSignatureVO> convertApplicationSignatureVoPage(Page<ApplicationSignature> page) {
        return ApplicationSignatureConvert.INSTANCE.convertApplicationSignatureVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param applicationSignatureDto: 应用签名配置DTO对象
     * @return List<ApplicationSignatureVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public List<ApplicationSignatureVO> list(ApplicationSignatureDTO applicationSignatureDto) {
        queryListCheck(applicationSignatureDto);
        ApplicationSignature applicationSignature = convertApplicationSignatureListQuery(applicationSignatureDto);
        QueryWrapper<ApplicationSignature> queryWrapper = new QueryWrapper<>(applicationSignature);
        buildListQueryWrapper(applicationSignature, queryWrapper);
        List<ApplicationSignature> applicationSignatureList = applicationSignatureRepository.list(queryWrapper);
        List<ApplicationSignatureVO> applicationSignatureVoList = convertApplicationSignatureVoList(applicationSignatureList);
        return assignment(applicationSignatureVoList);
    }

    /**
     * 集合条件检查
     *
     * @param applicationSignatureDto: 应用签名配置DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(ApplicationSignatureDTO applicationSignatureDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param applicationSignatureDto: 应用签名配置DTO对象
     * @return Page<ApplicationSignature>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApplicationSignature convertApplicationSignatureListQuery(ApplicationSignatureDTO applicationSignatureDto) {
        return ApplicationSignatureConvert.INSTANCE.convertApplicationSignature(applicationSignatureDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param applicationSignature: 应用签名配置
     * @param queryWrapper:         查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(ApplicationSignature applicationSignature, QueryWrapper<ApplicationSignature> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param applicationSignatureList: 应用签名配置列表
     * @return List<ApplicationSignatureVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<ApplicationSignatureVO> convertApplicationSignatureVoList(List<ApplicationSignature> applicationSignatureList) {
        return ApplicationSignatureConvert.INSTANCE.convertApplicationSignatureVoList(applicationSignatureList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param applicationSignatureVoList: 应用签名配置VO列表
     * @return List<ApplicationSignature>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private List<ApplicationSignatureVO> assignment(List<ApplicationSignatureVO> applicationSignatureVoList) {
        applicationSignatureVoList.forEach(applicationSignatureVO -> {
        });
        return applicationSignatureVoList;
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return ApplicationSignatureVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public ApplicationSignatureVO getById(Long id) {
        ApplicationSignature applicationSignature = applicationSignatureRepository.getById(id);
        ApplicationSignatureVO applicationSignatureVo = convertApplicationSignatureVo(applicationSignature);
        return assignment(applicationSignatureVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param applicationSignature: 应用签名配置
     * @return ApplicationSignatureVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApplicationSignatureVO convertApplicationSignatureVo(ApplicationSignature applicationSignature) {
        return ApplicationSignatureConvert.INSTANCE.convertApplicationSignatureVo(applicationSignature);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param applicationSignatureVO: 应用签名配置VO
     * @return ApplicationSignature
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApplicationSignatureVO assignment(ApplicationSignatureVO applicationSignatureVO) {
        return applicationSignatureVO;
    }

    /**
     * 新增应用签名配置
     *
     * @param applicationSignatureSaveDto 应用签名配置新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean save(ApplicationSignatureSaveDTO applicationSignatureSaveDto) {
        saveCheck(applicationSignatureSaveDto);
        ApplicationSignature applicationSignature = convertApplicationSignatureSaveModel(applicationSignatureSaveDto);
        applicationRepository.clearApplicationDataCache(applicationSignature.getAppId());
        return applicationSignatureRepository.save(applicationSignature);
    }

    /**
     * 保存检查
     *
     * @param applicationSignatureSaveDto: 应用签名配置保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(ApplicationSignatureSaveDTO applicationSignatureSaveDto) {

    }

    /**
     * 新增模型转换
     *
     * @param applicationSignatureSaveDto: 应用签名配置保存Dto
     * @return ApplicationSignature
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApplicationSignature convertApplicationSignatureSaveModel(ApplicationSignatureSaveDTO applicationSignatureSaveDto) {
        return ApplicationSignatureConvert.INSTANCE.convertApplicationSignature(applicationSignatureSaveDto);
    }

    /**
     * 修改应用签名配置
     *
     * @param applicationSignatureUpdateDto 应用签名配置修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean updateById(ApplicationSignatureUpdateDTO applicationSignatureUpdateDto) {
        updateCheck(applicationSignatureUpdateDto);
        ApplicationSignature applicationSignature = convertUpdateApplicationSignatureModel(applicationSignatureUpdateDto);
        LambdaUpdateWrapper<ApplicationSignature> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(applicationSignature, lambdaUpdateWrapper);
        applicationRepository.clearApplicationDataCache(applicationSignature.getAppId());
        return applicationSignatureRepository.update(applicationSignature, lambdaUpdateWrapper);
    }

    /**
     * 更新检查
     *
     * @param applicationSignatureUpdateDto: 应用签名配置更新对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(ApplicationSignatureUpdateDTO applicationSignatureUpdateDto) {

    }

    /**
     * 构建修改条件
     *
     * @param applicationSignature: 应用签名配置
     * @param updateWrapper:        更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(ApplicationSignature applicationSignature, LambdaUpdateWrapper<ApplicationSignature> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(ApplicationSignature::getId, applicationSignature.getId());
    }

    /**
     * 修改模型转换
     *
     * @param applicationSignatureUpdateDto: 应用签名配置更新对象
     * @return ApplicationSignature
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public ApplicationSignature convertUpdateApplicationSignatureModel(ApplicationSignatureUpdateDTO applicationSignatureUpdateDto) {
        ArgumentAssert.notNull(applicationSignatureUpdateDto.getId(), "id不能为空");
        return ApplicationSignatureConvert.INSTANCE.convertApplicationSignature(applicationSignatureUpdateDto);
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
        ApplicationSignature applicationSignature = applicationSignatureRepository.getById(id);
        ArgumentAssert.notNull(applicationSignature, "应用签名配置为空，无法删除");
        applicationRepository.clearApplicationDataCache(applicationSignature.getAppId());
        return applicationSignatureRepository.removeById(id);
    }

    @Override
    public ApplicationSignatureVO getByAppId(String appId) {
        ApplicationSignature applicationSignature = applicationSignatureRepository.getByAppId(appId);
        ApplicationSignatureVO applicationSignatureVo = convertApplicationSignatureVo(applicationSignature);
        return assignment(applicationSignatureVo);
    }
}

