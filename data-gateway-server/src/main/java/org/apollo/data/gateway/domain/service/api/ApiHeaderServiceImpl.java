package org.apollo.data.gateway.domain.service.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.github.sparkzxl.core.util.ArgumentAssert;
import jakarta.servlet.http.HttpServletResponse;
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
 * <p>CRUD 骨架继承 {@link AbstractApiChildService}（审计 R-01），本类只保留请求头差异点：
 * headerKey 唯一性校验与 apiId 防改校验、接口数据缓存的提交后失效时机。
 * {@code @Transactional} 保留在本类公共方法上，代理入口不变。</p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
public class ApiHeaderServiceImpl extends AbstractApiChildService<ApiHeader, ApiHeaderDTO, ApiHeaderSaveDTO, ApiHeaderUpdateDTO, ApiHeaderVO> implements ApiHeaderService {

    private final ApiHeaderRepository apiHeaderRepository;

    public ApiHeaderServiceImpl(ApiHeaderRepository apiHeaderRepository,
                                ApiRepository apiRepository,
                                TransactionCacheEvictionSupport transactionCacheEvictionSupport) {
        super(apiRepository, transactionCacheEvictionSupport);
        this.apiHeaderRepository = apiHeaderRepository;
    }

    @Override
    protected IService<ApiHeader> getRepository() {
        return apiHeaderRepository;
    }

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
        return pageInternal(page, apiHeaderDto);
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
        return listInternal(apiHeaderDto);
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
        return getByIdInternal(id);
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
        return saveInternal(apiHeaderSaveDto);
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
        return updateByIdInternal(apiHeaderUpdateDto);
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
        return deleteByIdInternal(id);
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

    // ==================================================================
    // 差异钩子实现
    // ==================================================================

    @Override
    protected Long updateId(ApiHeaderUpdateDTO apiHeaderUpdateDto) {
        return apiHeaderUpdateDto.getId();
    }

    @Override
    protected ApiHeader convertPageQuery(ApiHeaderDTO apiHeaderDto) {
        return ApiHeaderConvert.INSTANCE.convertApiHeader(apiHeaderDto);
    }

    @Override
    protected ApiHeader convertListQuery(ApiHeaderDTO apiHeaderDto) {
        return ApiHeaderConvert.INSTANCE.convertApiHeader(apiHeaderDto);
    }

    @Override
    protected ApiHeader convertSaveModel(ApiHeaderSaveDTO apiHeaderSaveDto) {
        return ApiHeaderConvert.INSTANCE.convertApiHeader(apiHeaderSaveDto);
    }

    @Override
    protected ApiHeader convertUpdateModel(ApiHeaderUpdateDTO apiHeaderUpdateDto) {
        ArgumentAssert.notNull(apiHeaderUpdateDto.getId(), "id不能为空");
        return ApiHeaderConvert.INSTANCE.convertApiHeader(apiHeaderUpdateDto);
    }

    @Override
    protected ApiHeaderVO convertVo(ApiHeader apiHeader) {
        return ApiHeaderConvert.INSTANCE.convertApiHeaderVo(apiHeader);
    }

    @Override
    protected Page<ApiHeaderVO> convertVoPage(Page<ApiHeader> page) {
        return ApiHeaderConvert.INSTANCE.convertApiHeaderVoPage(page);
    }

    @Override
    protected List<ApiHeaderVO> convertVoList(List<ApiHeader> apiHeaderList) {
        return ApiHeaderConvert.INSTANCE.convertApiHeaderVoList(apiHeaderList);
    }

    @Override
    protected String notFoundMessage() {
        return "API请求头定义不存在，无法删除";
    }

    @Override
    protected void buildUpdateWrapper(ApiHeader apiHeader, LambdaUpdateWrapper<ApiHeader> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(ApiHeader::getId, apiHeader.getId());
    }

    @Override
    protected void evictApiDataCacheOnSave(ApiHeader apiHeader) {
        transactionCacheEvictionSupport.evictAfterCommit("保存API请求头后清理API数据缓存",
                () -> apiRepository.clearApiDataCache(apiHeader.getApiId()));
    }

    @Override
    protected boolean updateEntity(ApiHeader apiHeader, LambdaUpdateWrapper<ApiHeader> updateWrapper) {
        transactionCacheEvictionSupport.evictAfterCommit("更新API请求头后清理API数据缓存",
                () -> apiRepository.clearApiDataCache(apiHeader.getApiId()));
        return apiHeaderRepository.update(apiHeader, updateWrapper);
    }

    @Override
    protected void evictApiDataCacheOnDelete(ApiHeader apiHeader) {
        transactionCacheEvictionSupport.evictAfterCommit("删除API请求头后清理API数据缓存",
                () -> apiRepository.clearApiDataCache(apiHeader.getApiId()));
    }

    /**
     * 保存检查
     *
     * @param apiHeaderSaveDto: API请求头定义保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    protected void saveCheck(ApiHeaderSaveDTO apiHeaderSaveDto) {
        long count = apiHeaderRepository.count(new LambdaQueryWrapper<ApiHeader>()
                .eq(ApiHeader::getApiId, apiHeaderSaveDto.getApiId())
                .eq(ApiHeader::getHeaderKey, apiHeaderSaveDto.getHeaderKey()));
        ArgumentAssert.isTrue(count == 0, "API接口header字段【{}】重复", apiHeaderSaveDto.getHeaderKey());
    }

    /**
     * 更新检查
     *
     * @param apiHeaderUpdateDto: API请求头定义更新对象
     * @param originalHeader:     更新前的API请求头定义
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    protected void updateCheck(ApiHeaderUpdateDTO apiHeaderUpdateDto, ApiHeader originalHeader) {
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
}