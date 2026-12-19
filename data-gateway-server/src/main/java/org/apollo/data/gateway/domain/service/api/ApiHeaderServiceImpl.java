package org.apollo.data.gateway.domain.service.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.api.ApiHeaderService;
import org.apollo.data.gateway.domain.convert.api.ApiHeaderConvert;
import org.apollo.data.gateway.domain.model.dto.api.ApiHeaderDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiHeaderSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiHeaderUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiHeaderVO;
import org.apollo.data.gateway.domain.repository.api.ApiHeaderRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiHeader;
import org.apollo.data.gateway.infrastructure.framework.cache.TransactionCacheEvictionSupport;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Objects;

/**
 * <p>
 * API请求头定义 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApiHeaderServiceImpl implements ApiHeaderService {

    private final ApiHeaderRepository apiHeaderRepository;
    private final ApiRepository apiRepository;
    private final TransactionCacheEvictionSupport transactionCacheEvictionSupport;

    /**
     * 分页条件查询
     *
     * @param apiHeaderDto: API请求头定义DTO对象
     * @param page:         分页入参
     * @return Page<ApiHeaderVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<ApiHeaderVO> page(Page<ApiHeader> page, ApiHeaderDTO apiHeaderDto) {
        queryPageCheck(apiHeaderDto);
        ApiHeader apiHeader = convertPageQueryApiHeader(apiHeaderDto);
        QueryWrapper<ApiHeader> queryWrapper = new QueryWrapper<>(apiHeader);
        buildPageQueryWrapper(apiHeader, queryWrapper);
        Page<ApiHeader> apiHeaderPage = apiHeaderRepository.page(page, queryWrapper);
        return assignment(convertApiHeaderVoPage(apiHeaderPage));
    }

    /**
     * 分页条件检查
     *
     * @param apiHeaderDto: API请求头定义DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(ApiHeaderDTO apiHeaderDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param apiHeaderDto: API请求头定义DTO对象
     * @return ApiHeader
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiHeader convertPageQueryApiHeader(ApiHeaderDTO apiHeaderDto) {
        return ApiHeaderConvert.INSTANCE.convertApiHeader(apiHeaderDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param apiHeader:    API请求头定义
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(ApiHeader apiHeader, QueryWrapper<ApiHeader> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param apiHeaderVOPage: 分页显示VO
     * @return Page<ApiHeader>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApiHeaderVO> assignment(Page<ApiHeaderVO> apiHeaderVOPage) {
        apiHeaderVOPage.getRecords().forEach(apiHeaderVO -> {
        });
        return apiHeaderVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<ApiHeader>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApiHeaderVO> convertApiHeaderVoPage(Page<ApiHeader> page) {
        return ApiHeaderConvert.INSTANCE.convertApiHeaderVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param apiHeaderDto: API请求头定义DTO对象
     * @return List<ApiHeaderVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public List<ApiHeaderVO> list(ApiHeaderDTO apiHeaderDto) {
        queryListCheck(apiHeaderDto);
        ApiHeader apiHeader = convertApiHeaderListQuery(apiHeaderDto);
        QueryWrapper<ApiHeader> queryWrapper = new QueryWrapper<>(apiHeader);
        buildListQueryWrapper(apiHeader, queryWrapper);
        List<ApiHeader> apiHeaderList = apiHeaderRepository.list(queryWrapper);
        List<ApiHeaderVO> apiHeaderVoList = convertApiHeaderVoList(apiHeaderList);
        return assignment(apiHeaderVoList);
    }

    /**
     * 集合条件检查
     *
     * @param apiHeaderDto: API请求头定义DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(ApiHeaderDTO apiHeaderDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param apiHeaderDto: API请求头定义DTO对象
     * @return Page<ApiHeader>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiHeader convertApiHeaderListQuery(ApiHeaderDTO apiHeaderDto) {
        return ApiHeaderConvert.INSTANCE.convertApiHeader(apiHeaderDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param apiHeader:    API请求头定义
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(ApiHeader apiHeader, QueryWrapper<ApiHeader> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param apiHeaderList: API请求头定义列表
     * @return List<ApiHeaderVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<ApiHeaderVO> convertApiHeaderVoList(List<ApiHeader> apiHeaderList) {
        return ApiHeaderConvert.INSTANCE.convertApiHeaderVoList(apiHeaderList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param apiHeaderVoList: API请求头定义VO列表
     * @return List<ApiHeader>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private List<ApiHeaderVO> assignment(List<ApiHeaderVO> apiHeaderVoList) {
        apiHeaderVoList.forEach(apiHeaderVO -> {
        });
        return apiHeaderVoList;
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return ApiHeaderVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public ApiHeaderVO getById(Long id) {
        ApiHeader apiHeader = apiHeaderRepository.getById(id);
        ApiHeaderVO apiHeaderVo = convertApiHeaderVo(apiHeader);
        return assignment(apiHeaderVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param apiHeader: API请求头定义
     * @return ApiHeaderVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiHeaderVO convertApiHeaderVo(ApiHeader apiHeader) {
        return ApiHeaderConvert.INSTANCE.convertApiHeaderVo(apiHeader);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param apiHeaderVO: API请求头定义VO
     * @return ApiHeader
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiHeaderVO assignment(ApiHeaderVO apiHeaderVO) {
        return apiHeaderVO;
    }

    /**
     * 新增API请求头定义
     *
     * @param apiHeaderSaveDto API请求头定义新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(ApiHeaderSaveDTO apiHeaderSaveDto) {
        saveCheck(apiHeaderSaveDto);
        ApiHeader apiHeader = convertApiHeaderSaveModel(apiHeaderSaveDto);
        transactionCacheEvictionSupport.evictAfterCommit("保存API请求头后清理API数据缓存",
                () -> apiRepository.clearApiDataCache(apiHeader.getApiId()));
        return apiHeaderRepository.save(apiHeader);
    }

    /**
     * 保存检查
     *
     * @param apiHeaderSaveDto: API请求头定义保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(ApiHeaderSaveDTO apiHeaderSaveDto) {
        long count = apiHeaderRepository.count(new LambdaQueryWrapper<ApiHeader>()
                .eq(ApiHeader::getApiId, apiHeaderSaveDto.getApiId())
                .eq(ApiHeader::getHeaderKey, apiHeaderSaveDto.getHeaderKey()));
        ArgumentAssert.isTrue(count == 0, "API接口header字段【{}】重复", apiHeaderSaveDto.getHeaderKey());
    }

    /**
     * 新增模型转换
     *
     * @param apiHeaderSaveDto: API请求头定义保存Dto
     * @return ApiHeader
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiHeader convertApiHeaderSaveModel(ApiHeaderSaveDTO apiHeaderSaveDto) {
        return ApiHeaderConvert.INSTANCE.convertApiHeader(apiHeaderSaveDto);
    }

    /**
     * 修改API请求头定义
     *
     * @param apiHeaderUpdateDto API请求头定义修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(ApiHeaderUpdateDTO apiHeaderUpdateDto) {
        ApiHeader originalHeader = apiHeaderRepository.getById(apiHeaderUpdateDto.getId());
        updateCheck(apiHeaderUpdateDto, originalHeader);
        ApiHeader apiHeader = convertUpdateApiHeaderModel(apiHeaderUpdateDto);
        LambdaUpdateWrapper<ApiHeader> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(apiHeader, lambdaUpdateWrapper);
        transactionCacheEvictionSupport.evictAfterCommit("更新API请求头后清理API数据缓存",
                () -> apiRepository.clearApiDataCache(apiHeader.getApiId()));
        return apiHeaderRepository.update(apiHeader, lambdaUpdateWrapper);
    }

    /**
     * 更新检查
     *
     * @param apiHeaderUpdateDto: API请求头定义更新对象
     * @param originalHeader:     更新前的API请求头定义
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(ApiHeaderUpdateDTO apiHeaderUpdateDto, ApiHeader originalHeader) {
        if (originalHeader != null) {
            // 所属接口 apiId 为不可变父键：变更会导致旧接口的数据缓存失效不到位（W-03）
            ArgumentAssert.isTrue(Objects.equals(originalHeader.getApiId(), apiHeaderUpdateDto.getApiId()),
                    "API请求头不允许变更所属接口");
        }
        long count = apiHeaderRepository.count(new LambdaQueryWrapper<ApiHeader>()
                .ne(ApiHeader::getId, apiHeaderUpdateDto.getId())
                .eq(ApiHeader::getApiId, apiHeaderUpdateDto.getApiId())
                .eq(ApiHeader::getHeaderKey, apiHeaderUpdateDto.getHeaderKey()));
        ArgumentAssert.isTrue(count == 0, "API接口header字段【{}】重复", apiHeaderUpdateDto.getHeaderKey());
    }

    /**
     * 构建修改条件
     *
     * @param apiHeader:     API请求头定义
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(ApiHeader apiHeader, LambdaUpdateWrapper<ApiHeader> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(ApiHeader::getId, apiHeader.getId());
    }

    /**
     * 修改模型转换
     *
     * @param apiHeaderUpdateDto: API请求头定义更新对象
     * @return ApiHeader
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public ApiHeader convertUpdateApiHeaderModel(ApiHeaderUpdateDTO apiHeaderUpdateDto) {
        ArgumentAssert.notNull(apiHeaderUpdateDto.getId(), "id不能为空");
        return ApiHeaderConvert.INSTANCE.convertApiHeader(apiHeaderUpdateDto);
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
        ApiHeader apiHeader = apiHeaderRepository.getById(id);
        ArgumentAssert.notNull(apiHeader, "API请求头定义不存在，无法删除");
        transactionCacheEvictionSupport.evictAfterCommit("删除API请求头后清理API数据缓存",
                () -> apiRepository.clearApiDataCache(apiHeader.getApiId()));
        return apiHeaderRepository.removeById(id);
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
     * @param apiHeaderDto API请求头定义导出DTO
     * @param response     http response
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public void exportData(ApiHeaderDTO apiHeaderDto, HttpServletResponse response) {

    }
}
