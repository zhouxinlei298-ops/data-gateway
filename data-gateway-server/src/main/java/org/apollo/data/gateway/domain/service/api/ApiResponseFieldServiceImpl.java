package org.apollo.data.gateway.domain.service.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.github.sparkzxl.core.util.ArgumentAssert;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.api.ApiResponseFieldService;
import org.apollo.data.gateway.domain.convert.api.ApiResponseFieldConvert;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseFieldDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseFieldSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseFieldUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiResponseFieldVO;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ApiResponseFieldRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
import org.apollo.data.gateway.infrastructure.framework.cache.TransactionCacheEvictionSupport;
import org.apollo.data.gateway.infrastructure.utils.FieldDefinitionValidator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Objects;

/**
 * <p>
 * API响应字段定义 服务实现类
 * </p>
 *
 * <p>CRUD 骨架继承 {@link AbstractApiChildService}（审计 R-01），本类只保留响应字段差异点：
 * fieldCode/fieldPath/fieldType 校验与字段层级校验（无 location 维度）、模型数据范围的刷新与裁剪、
 * 提交后缓存失效在更新前注册与删除路径的即时清理形态（保持原行为）。
 * {@code @Transactional} 保留在本类公共方法上，代理入口不变。</p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
public class ApiResponseFieldServiceImpl extends AbstractApiChildService<ApiResponseField, ApiResponseFieldDTO, ApiResponseFieldSaveDTO, ApiResponseFieldUpdateDTO, ApiResponseFieldVO> implements ApiResponseFieldService {

    private final ApiResponseFieldRepository apiResponseFieldRepository;
    private final ModelScopeRefreshService modelScopeRefreshService;

    public ApiResponseFieldServiceImpl(ApiResponseFieldRepository apiResponseFieldRepository,
                                       ApiRepository apiRepository,
                                       ModelScopeRefreshService modelScopeRefreshService,
                                       TransactionCacheEvictionSupport transactionCacheEvictionSupport) {
        super(apiRepository, transactionCacheEvictionSupport);
        this.apiResponseFieldRepository = apiResponseFieldRepository;
        this.modelScopeRefreshService = modelScopeRefreshService;
    }

    @Override
    protected IService<ApiResponseField> getRepository() {
        return apiResponseFieldRepository;
    }

    /**
     * 分页条件查询
     *
     * @param apiResponseFieldDto: API响应字段定义DTO对象
     * @param page:                分页入参
     * @return Page<ApiResponseFieldVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<ApiResponseFieldVO> page(Page<ApiResponseField> page, ApiResponseFieldDTO apiResponseFieldDto) {
        return pageInternal(page, apiResponseFieldDto);
    }

    /**
     * 集合条件查询
     *
     * @param apiResponseFieldDto: API响应字段定义DTO对象
     * @return List<ApiResponseFieldVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public List<ApiResponseFieldVO> list(ApiResponseFieldDTO apiResponseFieldDto) {
        return listInternal(apiResponseFieldDto);
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return ApiResponseFieldVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public ApiResponseFieldVO getById(Long id) {
        return getByIdInternal(id);
    }

    /**
     * 新增API响应字段定义
     *
     * @param apiResponseFieldSaveDto API响应字段定义新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(ApiResponseFieldSaveDTO apiResponseFieldSaveDto) {
        return saveInternal(apiResponseFieldSaveDto);
    }

    /**
     * 修改API响应字段定义
     *
     * @param apiResponseFieldUpdateDto API响应字段定义修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(ApiResponseFieldUpdateDTO apiResponseFieldUpdateDto) {
        return updateByIdInternal(apiResponseFieldUpdateDto);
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
     * @param apiResponseFieldDto API响应字段定义导出DTO
     * @param response            http response
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public void exportData(ApiResponseFieldDTO apiResponseFieldDto, HttpServletResponse response) {

    }

    // ==================================================================
    // 差异钩子实现
    // ==================================================================

    @Override
    protected Long updateId(ApiResponseFieldUpdateDTO apiResponseFieldUpdateDto) {
        return apiResponseFieldUpdateDto.getId();
    }

    @Override
    protected ApiResponseField convertPageQuery(ApiResponseFieldDTO apiResponseFieldDto) {
        return ApiResponseFieldConvert.INSTANCE.convertApiResponseField(apiResponseFieldDto);
    }

    @Override
    protected ApiResponseField convertListQuery(ApiResponseFieldDTO apiResponseFieldDto) {
        return ApiResponseFieldConvert.INSTANCE.convertApiResponseField(apiResponseFieldDto);
    }

    @Override
    protected ApiResponseField convertSaveModel(ApiResponseFieldSaveDTO apiResponseFieldSaveDto) {
        return ApiResponseFieldConvert.INSTANCE.convertApiResponseField(apiResponseFieldSaveDto);
    }

    @Override
    protected ApiResponseField convertUpdateModel(ApiResponseFieldUpdateDTO apiResponseFieldUpdateDto) {
        ArgumentAssert.notNull(apiResponseFieldUpdateDto.getId(), "id不能为空");
        return ApiResponseFieldConvert.INSTANCE.convertApiResponseField(apiResponseFieldUpdateDto);
    }

    @Override
    protected ApiResponseFieldVO convertVo(ApiResponseField apiResponseField) {
        return ApiResponseFieldConvert.INSTANCE.convertApiResponseFieldVo(apiResponseField);
    }

    @Override
    protected Page<ApiResponseFieldVO> convertVoPage(Page<ApiResponseField> page) {
        return ApiResponseFieldConvert.INSTANCE.convertApiResponseFieldVoPage(page);
    }

    @Override
    protected List<ApiResponseFieldVO> convertVoList(List<ApiResponseField> apiResponseFieldList) {
        return ApiResponseFieldConvert.INSTANCE.convertApiResponseFieldVoList(apiResponseFieldList);
    }

    @Override
    protected String notFoundMessage() {
        return "API响应字段定义不存在，无法删除";
    }

    @Override
    protected void buildUpdateWrapper(ApiResponseField apiResponseField, LambdaUpdateWrapper<ApiResponseField> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(ApiResponseField::getId, apiResponseField.getId());
    }

    @Override
    protected void evictApiDataCacheOnSave(ApiResponseField apiResponseField) {
        transactionCacheEvictionSupport.evictAfterCommit("保存API响应字段后清理API数据缓存",
                () -> apiRepository.clearApiDataCache(apiResponseField.getApiId()));
    }

    @Override
    protected boolean updateEntity(ApiResponseField apiResponseField, LambdaUpdateWrapper<ApiResponseField> updateWrapper) {
        transactionCacheEvictionSupport.evictAfterCommit("更新API响应字段后清理API数据缓存",
                () -> apiRepository.clearApiDataCache(apiResponseField.getApiId()));
        return apiResponseFieldRepository.update(apiResponseField, updateWrapper);
    }

    @Override
    protected void afterUpdateSuccess(ApiResponseFieldUpdateDTO apiResponseFieldUpdateDto,
                                      ApiResponseField originalField,
                                      ApiResponseField apiResponseField) {
        modelScopeRefreshService.refreshModelDataScopeByField(apiResponseField.getApiId(), apiResponseField.getModelDataId());
        if (originalField != null) {
            modelScopeRefreshService.pruneModelDataScope(originalField.getApiId(), originalField.getModelDataId());
        }
    }

    @Override
    protected void evictApiDataCacheOnDelete(ApiResponseField apiResponseField) {
        // 保持原行为：删除路径为事务内即时清理（与其余子表的提交后失效形态不同，不自作对齐）
        apiRepository.clearApiDataCache(apiResponseField.getApiId());
    }

    @Override
    protected void afterDeleteSuccess(ApiResponseField apiResponseField) {
        modelScopeRefreshService.pruneModelDataScope(apiResponseField.getApiId(), apiResponseField.getModelDataId());
    }

    @Override
    protected void afterSaveSuccess(ApiResponseField apiResponseField) {
        modelScopeRefreshService.refreshModelDataScopeByField(apiResponseField.getApiId(), apiResponseField.getModelDataId());
    }

    /**
     * 保存检查
     *
     * @param apiResponseFieldSaveDto: API响应字段定义保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    protected void saveCheck(ApiResponseFieldSaveDTO apiResponseFieldSaveDto) {
        FieldDefinitionValidator.validate(
                apiResponseFieldSaveDto.getFieldCode(),
                apiResponseFieldSaveDto.getFieldPath(),
                apiResponseFieldSaveDto.getFieldType());
        Long apiId = apiResponseFieldSaveDto.getApiId();
        long count = apiResponseFieldRepository.count(new LambdaQueryWrapper<ApiResponseField>()
                .eq(ApiResponseField::getApiId, apiId)
                .eq(ApiResponseField::getFieldCode, apiResponseFieldSaveDto.getFieldCode()));
        ArgumentAssert.isTrue(count == 0, "资源出参字段【{}】重复", apiResponseFieldSaveDto.getFieldCode());
        validateFieldHierarchy(
                null,
                apiId,
                apiResponseFieldSaveDto.getFieldCode(),
                apiResponseFieldSaveDto.getFieldPath(),
                apiResponseFieldSaveDto.getFieldType());
    }

    /**
     * 更新检查
     *
     * @param apiResponseFieldUpdateDto: API响应字段定义更新对象
     * @param originalField:             更新前的API响应字段定义
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    protected void updateCheck(ApiResponseFieldUpdateDTO apiResponseFieldUpdateDto, ApiResponseField originalField) {
        FieldDefinitionValidator.validate(
                apiResponseFieldUpdateDto.getFieldCode(),
                apiResponseFieldUpdateDto.getFieldPath(),
                apiResponseFieldUpdateDto.getFieldType());
        if (originalField != null) {
            // 所属接口 apiId 为不可变父键：变更会导致旧接口的数据缓存失效不到位（W-03）
            ArgumentAssert.isTrue(Objects.equals(originalField.getApiId(), apiResponseFieldUpdateDto.getApiId()),
                    "API响应字段不允许变更所属接口");
        }
        Long apiId = apiResponseFieldUpdateDto.getApiId();
        long count = apiResponseFieldRepository.count(new LambdaQueryWrapper<ApiResponseField>()
                .ne(ApiResponseField::getId, apiResponseFieldUpdateDto.getId())
                .eq(ApiResponseField::getApiId, apiId)
                .eq(ApiResponseField::getFieldCode, apiResponseFieldUpdateDto.getFieldCode()));
        ArgumentAssert.isTrue(count == 0, "资源出参字段【{}】重复", apiResponseFieldUpdateDto.getFieldCode());
        validateFieldHierarchy(
                apiResponseFieldUpdateDto.getId(),
                apiId,
                apiResponseFieldUpdateDto.getFieldCode(),
                apiResponseFieldUpdateDto.getFieldPath(),
                apiResponseFieldUpdateDto.getFieldType());
    }

    private void validateFieldHierarchy(Long id,
                                        Long apiId,
                                        String fieldCode,
                                        String fieldPath,
                                        String fieldType) {
        FieldDefinitionValidator.ParentField parentField = FieldDefinitionValidator.resolveParentField(fieldCode, fieldPath);
        if (parentField != null) {
            ArgumentAssert.isTrue(!FieldDefinitionValidator.isContainerFieldType(fieldType), "对象/集合子字段不能再配置为对象或数组");
            ApiResponseField parent = apiResponseFieldRepository.getOne(new LambdaQueryWrapper<ApiResponseField>()
                    .ne(id != null, ApiResponseField::getId, id)
                    .eq(ApiResponseField::getApiId, apiId)
                    .eq(ApiResponseField::getFieldCode, parentField.code())
                    .eq(ApiResponseField::getFieldPath, parentField.path())
                    .last("limit 1"));
            ArgumentAssert.notNull(parent, "资源出参字段【{}】的父字段【{}】不存在", fieldCode, parentField.code());
            ArgumentAssert.isTrue(FieldDefinitionValidator.isContainerFieldType(parent.getFieldType()),
                    "响应字段【{}】的父字段【{}】必须是对象或数组", fieldCode, parentField.code());
            return;
        }
        long childCount = apiResponseFieldRepository.count(new LambdaQueryWrapper<ApiResponseField>()
                .ne(id != null, ApiResponseField::getId, id)
                .eq(ApiResponseField::getApiId, apiId)
                .likeRight(ApiResponseField::getFieldCode, fieldCode + ".")
                .likeRight(ApiResponseField::getFieldPath, fieldPath + "/"));
        ArgumentAssert.isTrue(childCount == 0 || FieldDefinitionValidator.isContainerFieldType(fieldType),
                "响应字段【{}】已有子字段，字段类型必须是对象或数组", fieldCode);
    }
}