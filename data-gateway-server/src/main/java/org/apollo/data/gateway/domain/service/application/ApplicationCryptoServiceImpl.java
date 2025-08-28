package org.apollo.data.gateway.domain.service.application;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.application.ApplicationCryptoService;
import org.apollo.data.gateway.domain.convert.application.ApplicationCryptoConvert;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationCryptoDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationCryptoSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationCryptoUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationCryptoVO;
import org.apollo.data.gateway.domain.repository.application.ApplicationCryptoRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationCrypto;
import org.apollo.data.gateway.infrastructure.framework.encrypt.EncryptTypeEnum;
import org.phoenix.core.context.RequestLocalContextHolder;
import org.phoenix.core.support.ArgumentAssert;
import org.phoenix.core.support.ArgumentException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * <p>
 * 应用加密配置 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApplicationCryptoServiceImpl implements ApplicationCryptoService {

    private final ApplicationCryptoRepository applicationCryptoRepository;
    private final ApplicationRepository applicationRepository;

    /**
     * 分页条件查询
     *
     * @param applicationCryptoDto: 应用加密配置DTO对象
     * @param page:                 分页入参
     * @return Page<ApplicationCryptoVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<ApplicationCryptoVO> page(Page<ApplicationCrypto> page, ApplicationCryptoDTO applicationCryptoDto) {
        queryPageCheck(applicationCryptoDto);
        ApplicationCrypto applicationCrypto = convertPageQueryApplicationCrypto(applicationCryptoDto);
        QueryWrapper<ApplicationCrypto> queryWrapper = new QueryWrapper<>(applicationCrypto);
        buildPageQueryWrapper(applicationCrypto, queryWrapper);
        Page<ApplicationCrypto> applicationCryptoPage = applicationCryptoRepository.page(page, queryWrapper);
        return assignment(convertApplicationCryptoVoPage(applicationCryptoPage));
    }

    /**
     * 分页条件检查
     *
     * @param applicationCryptoDto: 应用加密配置DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(ApplicationCryptoDTO applicationCryptoDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param applicationCryptoDto: 应用加密配置DTO对象
     * @return ApplicationCrypto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApplicationCrypto convertPageQueryApplicationCrypto(ApplicationCryptoDTO applicationCryptoDto) {
        return ApplicationCryptoConvert.INSTANCE.convertApplicationCrypto(applicationCryptoDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param applicationCrypto: 应用加密配置
     * @param queryWrapper:      查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(ApplicationCrypto applicationCrypto, QueryWrapper<ApplicationCrypto> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param applicationCryptoVOPage: 分页显示VO
     * @return Page<ApplicationCrypto>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApplicationCryptoVO> assignment(Page<ApplicationCryptoVO> applicationCryptoVOPage) {
        applicationCryptoVOPage.getRecords().forEach(applicationCryptoVO -> {
        });
        return applicationCryptoVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<ApplicationCrypto>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApplicationCryptoVO> convertApplicationCryptoVoPage(Page<ApplicationCrypto> page) {
        return ApplicationCryptoConvert.INSTANCE.convertApplicationCryptoVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param applicationCryptoDto: 应用加密配置DTO对象
     * @return List<ApplicationCryptoVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public List<ApplicationCryptoVO> list(ApplicationCryptoDTO applicationCryptoDto) {
        queryListCheck(applicationCryptoDto);
        ApplicationCrypto applicationCrypto = convertApplicationCryptoListQuery(applicationCryptoDto);
        QueryWrapper<ApplicationCrypto> queryWrapper = new QueryWrapper<>(applicationCrypto);
        buildListQueryWrapper(applicationCrypto, queryWrapper);
        List<ApplicationCrypto> applicationCryptoList = applicationCryptoRepository.list(queryWrapper);
        List<ApplicationCryptoVO> applicationCryptoVoList = convertApplicationCryptoVoList(applicationCryptoList);
        return assignment(applicationCryptoVoList);
    }

    /**
     * 集合条件检查
     *
     * @param applicationCryptoDto: 应用加密配置DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(ApplicationCryptoDTO applicationCryptoDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param applicationCryptoDto: 应用加密配置DTO对象
     * @return Page<ApplicationCrypto>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApplicationCrypto convertApplicationCryptoListQuery(ApplicationCryptoDTO applicationCryptoDto) {
        return ApplicationCryptoConvert.INSTANCE.convertApplicationCrypto(applicationCryptoDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param applicationCrypto: 应用加密配置
     * @param queryWrapper:      查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(ApplicationCrypto applicationCrypto, QueryWrapper<ApplicationCrypto> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param applicationCryptoList: 应用加密配置列表
     * @return List<ApplicationCryptoVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<ApplicationCryptoVO> convertApplicationCryptoVoList(List<ApplicationCrypto> applicationCryptoList) {
        return ApplicationCryptoConvert.INSTANCE.convertApplicationCryptoVoList(applicationCryptoList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param applicationCryptoVoList: 应用加密配置VO列表
     * @return List<ApplicationCrypto>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private List<ApplicationCryptoVO> assignment(List<ApplicationCryptoVO> applicationCryptoVoList) {
        applicationCryptoVoList.forEach(applicationCryptoVO -> {
        });
        return applicationCryptoVoList;
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return ApplicationCryptoVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public ApplicationCryptoVO getById(Long id) {
        ApplicationCrypto applicationCrypto = applicationCryptoRepository.getById(id);
        ApplicationCryptoVO applicationCryptoVo = convertApplicationCryptoVo(applicationCrypto);
        return assignment(applicationCryptoVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param applicationCrypto: 应用加密配置
     * @return ApplicationCryptoVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApplicationCryptoVO convertApplicationCryptoVo(ApplicationCrypto applicationCrypto) {
        return ApplicationCryptoConvert.INSTANCE.convertApplicationCryptoVo(applicationCrypto);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param applicationCryptoVO: 应用加密配置VO
     * @return ApplicationCrypto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApplicationCryptoVO assignment(ApplicationCryptoVO applicationCryptoVO) {
        return applicationCryptoVO;
    }

    /**
     * 新增应用加密配置
     *
     * @param applicationCryptoSaveDto 应用加密配置新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean save(ApplicationCryptoSaveDTO applicationCryptoSaveDto) {
        saveCheck(applicationCryptoSaveDto);
        ApplicationCrypto applicationCrypto = convertApplicationCryptoSaveModel(applicationCryptoSaveDto);
        applicationRepository.clearApplicationDataCache(applicationCrypto.getAppId());
        return applicationCryptoRepository.save(applicationCrypto);
    }

    /**
     * 保存检查
     *
     * @param applicationCryptoSaveDto: 应用加密配置保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(ApplicationCryptoSaveDTO applicationCryptoSaveDto) {
        String cryptoType = applicationCryptoSaveDto.getCryptoType();
        EncryptTypeEnum encryptTypeEnum = EncryptTypeEnum.getEnumByCode(cryptoType);
        // 验证加密类型
        ArgumentAssert.notNull(encryptTypeEnum, "未知加密算法");
        switch (encryptTypeEnum) {
            case SM4:
                // 验证SM4加密所需参数
                ArgumentAssert.notEmpty(applicationCryptoSaveDto.getAlgorithmName(), "加密算法名称不能为空");
                ArgumentAssert.notEmpty(applicationCryptoSaveDto.getCryptoKey(), "加密key不能为空");
                ArgumentAssert.notEmpty(applicationCryptoSaveDto.getCryptoIv(), "加密向量不能为空");
                applicationCryptoSaveDto.setPublicKey(null);
                applicationCryptoSaveDto.setPrivateKey(null);
                break;
            case RSA:
                // 验证RSA加密所需参数
                ArgumentAssert.notEmpty(applicationCryptoSaveDto.getPublicKey(), "公钥不能为空");
                ArgumentAssert.notEmpty(applicationCryptoSaveDto.getPrivateKey(), "私钥不能为空");
                applicationCryptoSaveDto.setAlgorithmName(null);
                applicationCryptoSaveDto.setCryptoKey(null);
                applicationCryptoSaveDto.setCryptoIv(null);
                break;
            default:
                throw new ArgumentException("暂不支持该加密算法");
        }

    }

    /**
     * 新增模型转换
     *
     * @param applicationCryptoSaveDto: 应用加密配置保存Dto
     * @return ApplicationCrypto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApplicationCrypto convertApplicationCryptoSaveModel(ApplicationCryptoSaveDTO applicationCryptoSaveDto) {
        return ApplicationCryptoConvert.INSTANCE.convertApplicationCrypto(applicationCryptoSaveDto);
    }

    /**
     * 修改应用加密配置
     *
     * @param applicationCryptoUpdateDto 应用加密配置修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean updateById(ApplicationCryptoUpdateDTO applicationCryptoUpdateDto) {
        updateCheck(applicationCryptoUpdateDto);
        ApplicationCrypto applicationCrypto = convertUpdateApplicationCryptoModel(applicationCryptoUpdateDto);
        LambdaUpdateWrapper<ApplicationCrypto> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(applicationCrypto, lambdaUpdateWrapper);
        applicationRepository.clearApplicationDataCache(applicationCrypto.getAppId());
        return applicationCryptoRepository.update(applicationCrypto, lambdaUpdateWrapper);
    }

    /**
     * 更新检查
     *
     * @param applicationCryptoUpdateDto: 应用加密配置更新对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(ApplicationCryptoUpdateDTO applicationCryptoUpdateDto) {
        String cryptoType = applicationCryptoUpdateDto.getCryptoType();
        EncryptTypeEnum encryptTypeEnum = EncryptTypeEnum.getEnumByCode(cryptoType);
        // 验证加密类型
        ArgumentAssert.notNull(encryptTypeEnum, "未知加密算法");
        switch (encryptTypeEnum) {
            case SM4:
                // 验证SM4加密所需参数
                ArgumentAssert.notEmpty(applicationCryptoUpdateDto.getAlgorithmName(), "加密算法名称不能为空");
                ArgumentAssert.notEmpty(applicationCryptoUpdateDto.getCryptoKey(), "加密key不能为空");
                ArgumentAssert.notEmpty(applicationCryptoUpdateDto.getCryptoIv(), "加密向量不能为空");
                applicationCryptoUpdateDto.setPublicKey(null);
                applicationCryptoUpdateDto.setPrivateKey(null);
                break;
            case RSA:
                // 验证RSA加密所需参数
                ArgumentAssert.notEmpty(applicationCryptoUpdateDto.getPublicKey(), "公钥不能为空");
                ArgumentAssert.notEmpty(applicationCryptoUpdateDto.getPrivateKey(), "私钥不能为空");
                applicationCryptoUpdateDto.setAlgorithmName(null);
                applicationCryptoUpdateDto.setCryptoKey(null);
                applicationCryptoUpdateDto.setCryptoIv(null);
                break;
            default:
                throw new ArgumentException("暂不支持该加密算法");
        }
    }

    /**
     * 构建修改条件
     *
     * @param applicationCrypto: 应用加密配置
     * @param updateWrapper:     更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(ApplicationCrypto applicationCrypto, LambdaUpdateWrapper<ApplicationCrypto> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(ApplicationCrypto::getId, applicationCrypto.getId());
    }

    /**
     * 修改模型转换
     *
     * @param applicationCryptoUpdateDto: 应用加密配置更新对象
     * @return ApplicationCrypto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public ApplicationCrypto convertUpdateApplicationCryptoModel(ApplicationCryptoUpdateDTO applicationCryptoUpdateDto) {
        ArgumentAssert.notNull(applicationCryptoUpdateDto.getId(), "id不能为空");
        return ApplicationCryptoConvert.INSTANCE.convertApplicationCrypto(applicationCryptoUpdateDto);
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
        ApplicationCrypto applicationCrypto = applicationCryptoRepository.getById(id);
        ArgumentAssert.notNull(applicationCrypto, "应用加密配置为空，无法删除");
        applicationRepository.clearApplicationDataCache(applicationCrypto.getAppId());
        return applicationCryptoRepository.removeById(id);
    }

    @Override
    public ApplicationCryptoVO getByAppId(String appId) {
        ApplicationCrypto applicationCrypto = applicationCryptoRepository.getByAppId(appId);
        ApplicationCryptoVO applicationCryptoVo = convertApplicationCryptoVo(applicationCrypto);
        return assignment(applicationCryptoVo);
    }
}

