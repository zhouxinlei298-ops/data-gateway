package org.apollo.data.gateway.domain.service.application;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.application.ApplicationService;
import org.apollo.data.gateway.domain.constant.CacheKeyDefinition;
import org.apollo.data.gateway.domain.convert.application.ApplicationConvert;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationVO;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.system.SegmentSequenceRepository;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.phoenix.cache.service.GeneralCacheService;
import org.phoenix.core.context.RequestLocalContextHolder;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 应用信息 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApplicationServiceImpl implements ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final SegmentSequenceRepository segmentSequenceRepository;
    private final GeneralCacheService generalCacheService;

    /**
     * 分页条件查询
     *
     * @param applicationDto: 应用信息DTO对象
     * @param page:           分页入参
     * @return Page<ApplicationVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<ApplicationVO> page(Page<Application> page, ApplicationDTO applicationDto) {
        queryPageCheck(applicationDto);
        Application application = convertPageQueryApplication(applicationDto);
        QueryWrapper<Application> queryWrapper = new QueryWrapper<>(application);
        buildPageQueryWrapper(application, queryWrapper);
        Page<Application> applicationPage = applicationRepository.page(page, queryWrapper);
        return assignment(convertApplicationVoPage(applicationPage));
    }

    /**
     * 分页条件检查
     *
     * @param applicationDto: 应用信息DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(ApplicationDTO applicationDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param applicationDto: 应用信息DTO对象
     * @return Application
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Application convertPageQueryApplication(ApplicationDTO applicationDto) {
        return ApplicationConvert.INSTANCE.convertApplication(applicationDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param application:  应用信息
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(Application application, QueryWrapper<Application> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param applicationVOPage: 分页显示VO
     * @return Page<Application>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApplicationVO> assignment(Page<ApplicationVO> applicationVOPage) {
        applicationVOPage.getRecords().forEach(applicationVO -> {
        });
        return applicationVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<Application>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApplicationVO> convertApplicationVoPage(Page<Application> page) {
        return ApplicationConvert.INSTANCE.convertApplicationVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param applicationDto: 应用信息DTO对象
     * @return List<ApplicationVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public List<ApplicationVO> list(ApplicationDTO applicationDto) {
        queryListCheck(applicationDto);
        Application application = convertApplicationListQuery(applicationDto);
        QueryWrapper<Application> queryWrapper = new QueryWrapper<>(application);
        buildListQueryWrapper(application, queryWrapper);
        List<Application> applicationList = applicationRepository.list(queryWrapper);
        List<ApplicationVO> applicationVoList = convertApplicationVoList(applicationList);
        return assignment(applicationVoList);
    }

    /**
     * 集合条件检查
     *
     * @param applicationDto: 应用信息DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(ApplicationDTO applicationDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param applicationDto: 应用信息DTO对象
     * @return Page<Application>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Application convertApplicationListQuery(ApplicationDTO applicationDto) {
        return ApplicationConvert.INSTANCE.convertApplication(applicationDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param application:  应用信息
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(Application application, QueryWrapper<Application> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param applicationList: 应用信息列表
     * @return List<ApplicationVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<ApplicationVO> convertApplicationVoList(List<Application> applicationList) {
        return ApplicationConvert.INSTANCE.convertApplicationVoList(applicationList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param applicationVoList: 应用信息VO列表
     * @return List<Application>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private List<ApplicationVO> assignment(List<ApplicationVO> applicationVoList) {
        applicationVoList.forEach(applicationVO -> {
        });
        return applicationVoList;
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return ApplicationVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public ApplicationVO getById(Long id) {
        Application application = applicationRepository.getById(id);
        ApplicationVO applicationVo = convertApplicationVo(application);
        return assignment(applicationVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param application: 应用信息
     * @return ApplicationVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApplicationVO convertApplicationVo(Application application) {
        return ApplicationConvert.INSTANCE.convertApplicationVo(application);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param applicationVO: 应用信息VO
     * @return Application
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApplicationVO assignment(ApplicationVO applicationVO) {
        return applicationVO;
    }

    @Override
    public ApplicationVO getByAppId(String appId) {
        Application application = applicationRepository.getByAppId(appId);
        ApplicationVO applicationVo = convertApplicationVo(application);
        return assignment(applicationVo);
    }

    /**
     * 新增应用信息
     *
     * @param applicationSaveDto 应用信息新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean save(ApplicationSaveDTO applicationSaveDto) {
        saveCheck(applicationSaveDto);
        Application application = convertApplicationSaveModel(applicationSaveDto);
        BigDecimal segmentSequenceId = segmentSequenceRepository.getSegmentSequenceId("application");
        String applicationId = "AP".concat(String.valueOf(segmentSequenceId));
        application.setAppId(applicationId);
        return applicationRepository.save(application);
    }

    /**
     * 保存检查
     *
     * @param applicationSaveDto: 应用信息保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(ApplicationSaveDTO applicationSaveDto) {
        String appType = applicationSaveDto.getAppType();
        long count = applicationRepository.count(new LambdaQueryWrapper<Application>().eq(Application::getAppType, appType));
        ArgumentAssert.isTrue(count == 0, "应用类型【{}】重复", appType);
    }

    /**
     * 新增模型转换
     *
     * @param applicationSaveDto: 应用信息保存Dto
     * @return Application
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Application convertApplicationSaveModel(ApplicationSaveDTO applicationSaveDto) {
        return ApplicationConvert.INSTANCE.convertApplication(applicationSaveDto);
    }

    /**
     * 修改应用信息
     *
     * @param applicationUpdateDto 应用信息修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean updateById(ApplicationUpdateDTO applicationUpdateDto) {
        updateCheck(applicationUpdateDto);
        Application application = convertUpdateApplicationModel(applicationUpdateDto);
        LambdaUpdateWrapper<Application> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(application, lambdaUpdateWrapper);
        applicationRepository.clearApplicationCache(application.getAppId());
        return applicationRepository.update(application, lambdaUpdateWrapper);
    }

    /**
     * 更新检查
     *
     * @param applicationUpdateDto: 应用信息更新对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(ApplicationUpdateDTO applicationUpdateDto) {
        String appType = applicationUpdateDto.getAppType();
        long count = applicationRepository.count(new LambdaQueryWrapper<Application>().ne(Application::getId, applicationUpdateDto.getId())
                .eq(Application::getAppType, appType));
        ArgumentAssert.isTrue(count == 0, "应用类型【{}】重复", appType);
    }

    /**
     * 构建修改条件
     *
     * @param application:   应用信息
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(Application application, LambdaUpdateWrapper<Application> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(Application::getId, application.getId());
    }

    /**
     * 修改模型转换
     *
     * @param applicationUpdateDto: 应用信息更新对象
     * @return Application
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public Application convertUpdateApplicationModel(ApplicationUpdateDTO applicationUpdateDto) {
        ArgumentAssert.notNull(applicationUpdateDto.getId(), "id不能为空");
        return ApplicationConvert.INSTANCE.convertApplication(applicationUpdateDto);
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
        Application application = applicationRepository.getById(id);
        ArgumentAssert.notNull(application, "应用数据不存在，无法删除");
        applicationRepository.clearApplicationCache(application.getAppId());
        return applicationRepository.removeById(id);
    }

    /**
     * Excel导入
     *
     * @param multipartFile: 文件
     * @return Integer
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Integer importExcel(MultipartFile multipartFile) {
        return 0;
    }

    /**
     * Excel导出
     *
     * @param applicationDto 应用信息导出DTO
     * @param response       http response
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public void exportData(ApplicationDTO applicationDto, HttpServletResponse response) {

    }
}

