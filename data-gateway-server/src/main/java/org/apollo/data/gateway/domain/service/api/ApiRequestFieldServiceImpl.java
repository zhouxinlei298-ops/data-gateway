package org.apollo.data.gateway.domain.service.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.github.sparkzxl.core.util.ArgumentAssert;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.api.ApiRequestFieldService;
import org.apollo.data.gateway.domain.convert.api.ApiRequestFieldConvert;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestFieldDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestFieldSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestFieldUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiRequestFieldVO;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRequestFieldRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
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
 * API请求字段定义 服务实现类
 * </p>
 *
 * <p>CRUD 骨架继承 {@link AbstractApiChildService}（审计 R-01），本类只保留请求字段差异点：
 * fieldCode/fieldPath/fieldType 校验与字段层级校验（含 location 维度）、模型数据范围的刷新与裁剪、
 * 提交后缓存失效在更新成功后注册的时机。{@code @Transactional} 保留在本类公共方法上，代理入口不变。</p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
public class ApiRequestFieldServiceImpl extends AbstractApiChildService<ApiRequestField, ApiRequestFieldDTO, ApiRequestFieldSaveDTO, ApiRequestFieldUpdateDTO, ApiRequestFieldVO> implements ApiRequestFieldService {

    private final ApiRequestFieldRepository apiRequestFieldRepository;
    private final ModelScopeRefreshService modelScopeRefreshService;

    public ApiRequestFieldServiceImpl(ApiRequestFieldRepository apiRequestFieldRepository,
                                      ApiRepository apiRepository,
                                      ModelScopeRefreshService modelScopeRefreshService,
                                      TransactionCacheEvictionSupport transactionCacheEvictionSupport) {
        super(apiRepository, transactionCacheEvictionSupport);
        this.apiRequestFieldRepository = apiRequestFieldRepository;
        this.modelScopeRefreshService = modelScopeRefreshService;
    }

    @Override
    protected IService<ApiRequestField> getRepository() {
        return apiRequestFieldRepository;
    }

    /**
     * 分页条件查询
     *
     * @param apiRequestFieldDto: API请求字段定义DTO对象
     * @param page:               分页入参
     * @return Page<ApiRequestFieldVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<ApiRequestFieldVO> page(Page<ApiRequestField> page, ApiRequestFieldDTO apiRequestFieldDto) {
        return pageInternal(page, apiRequestFieldDto);
    }

    /**
     * 集合条件查询
     *
     * @param apiRequestFieldDto: API请求字段定义DTO对象
     * @return List<ApiRequestFieldVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public List<ApiRequestFieldVO> list(ApiRequestFieldDTO apiRequestFieldDto) {
        return listInternal(apiRequestFieldDto);
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return ApiRequestFieldVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public ApiRequestFieldVO getById(Long id) {
        return getByIdInternal(id);
    }

    /**
     * 新增API请求字段定义
     *
     * @param apiRequestFieldSaveDto API请求字段定义新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(ApiRequestFieldSaveDTO apiRequestFieldSaveDto) {
        return saveInternal(apiRequestFieldSaveDto);
    }

    /**
     * 修改API请求字段定义
     *
     * @param apiRequestFieldUpdateDto API请求字段定义修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(ApiRequestFieldUpdateDTO apiRequestFieldUpdateDto) {
        return updateByIdInternal(apiRequestFieldUpdateDto);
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
     * @param apiRequestFieldDto API请求字段定义导出DTO
     * @param response           http response
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public void exportData(ApiRequestFieldDTO apiRequestFieldDto, HttpServletResponse response) {

    }

    // ==================================================================
    // 差异钩子实现
    // ==================================================================

    @Override
    protected Long updateId(ApiRequestFieldUpdateDTO apiRequestFieldUpdateDto) {
        return apiRequestFieldUpdateDto.getId();
    }

    @Override
    protected ApiRequestField convertPageQuery(ApiRequestFieldDTO apiRequestFieldDto) {
        return ApiRequestFieldConvert.INSTANCE.convertApiRequestField(apiRequestFieldDto);
    }

    @Override
    protected ApiRequestField convertListQuery(ApiRequestFieldDTO apiRequestFieldDto) {
        return ApiRequestFieldConvert.INSTANCE.convertApiRequestField(apiRequestFieldDto);
    }

    @Override
    protected ApiRequestField convertSaveModel(ApiRequestFieldSaveDTO apiRequestFieldSaveDto) {
        return ApiRequestFieldConvert.INSTANCE.convertApiRequestField(apiRequestFieldSaveDto);
    }

    @Override
    protected ApiRequestField convertUpdateModel(ApiRequestFieldUpdateDTO apiRequestFieldUpdateDto) {
        ArgumentAssert.notNull(apiRequestFieldUpdateDto.getId(), "id不能为空");
        return ApiRequestFieldConvert.INSTANCE.convertApiRequestField(apiRequestFieldUpdateDto);
    }

    @Override
    protected ApiRequestFieldVO convertVo(ApiRequestField apiRequestField) {
        return ApiRequestFieldConvert.INSTANCE.convertApiRequestFieldVo(apiRequestField);
    }

    @Override
    protected Page<ApiRequestFieldVO> convertVoPage(Page<ApiRequestField> page) {
        return ApiRequestFieldConvert.INSTANCE.convertApiRequestFieldVoPage(page);
    }

    @Override
    protected List<ApiRequestFieldVO> convertVoList(List<ApiRequestField> apiRequestFieldList) {
        return ApiRequestFieldConvert.INSTANCE.convertApiRequestFieldVoList(apiRequestFieldList);
    }

    @Override
    protected String notFoundMessage() {
        return "API请求字段定义不存在，无法删除";
    }

    @Override
    protected void buildUpdateWrapper(ApiRequestField apiRequestField, LambdaUpdateWrapper<ApiRequestField> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(ApiRequestField::getId, apiRequestField.getId());
    }

    @Override
    protected void evictApiDataCacheOnSave(ApiRequestField apiRequestField) {
        transactionCacheEvictionSupport.evictAfterCommit("保存API请求字段后清理API数据缓存",
                () -> apiRepository.clearApiDataCache(apiRequestField.getApiId()));
    }

    @Override
    protected void afterSaveSuccess(ApiRequestField apiRequestField) {
        modelScopeRefreshService.refreshModelDataScopeByField(apiRequestField.getApiId(), apiRequestField.getModelDataId());
    }

    @Override
    protected void afterUpdateSuccess(ApiRequestFieldUpdateDTO apiRequestFieldUpdateDto,
                                      ApiRequestField originalField,
                                      ApiRequestField apiRequestField) {
        Long apiId = apiRequestField.getApiId();
        transactionCacheEvictionSupport.evictAfterCommit("更新API请求字段后清理API数据缓存",
                () -> apiRepository.clearApiDataCache(apiId));
        modelScopeRefreshService.refreshModelDataScopeByField(apiId, apiRequestField.getModelDataId());
        if (originalField != null) {
            modelScopeRefreshService.pruneModelDataScope(originalField.getApiId(), originalField.getModelDataId());
        }
    }

    @Override
    protected void evictApiDataCacheOnDelete(ApiRequestField apiRequestField) {
        transactionCacheEvictionSupport.evictAfterCommit("删除API请求字段后清理API数据缓存",
                () -> apiRepository.clearApiDataCache(apiRequestField.getApiId()));
    }

    @Override
    protected void afterDeleteSuccess(ApiRequestField apiRequestField) {
        modelScopeRefreshService.pruneModelDataScope(apiRequestField.getApiId(), apiRequestField.getModelDataId());
    }

    /**
     * 保存检查
     *
     * @param apiRequestFieldSaveDto: API请求字段定义保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    protected void saveCheck(ApiRequestFieldSaveDTO apiRequestFieldSaveDto) {
        FieldDefinitionValidator.validate(
                apiRequestFieldSaveDto.getFieldCode(),
                apiRequestFieldSaveDto.getFieldPath(),
                apiRequestFieldSaveDto.getFieldType());
        long count = apiRequestFieldRepository.count(new LambdaQueryWrapper<ApiRequestField>()
                .eq(ApiRequestField::getApiId, apiRequestFieldSaveDto.getApiId())
                .eq(ApiRequestField::getFieldCode, apiRequestFieldSaveDto.getFieldCode())
                .eq(ApiRequestField::getLocation, apiRequestFieldSaveDto.getLocation()));
        ArgumentAssert.isTrue(count == 0, "资源入参字段【{}】重复", apiRequestFieldSaveDto.getFieldCode());
        validateFieldHierarchy(
                null,
                apiRequestFieldSaveDto.getApiId(),
                apiRequestFieldSaveDto.getLocation(),
                apiRequestFieldSaveDto.getFieldCode(),
                apiRequestFieldSaveDto.getFieldPath(),
                apiRequestFieldSaveDto.getFieldType());
    }

    /**
     * 更新检查
     *
     * @param apiRequestFieldUpdateDto: API请求字段定义更新对象
     * @param originalField:            更新前的API请求字段定义
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    protected void updateCheck(ApiRequestFieldUpdateDTO apiRequestFieldUpdateDto, ApiRequestField originalField) {
        FieldDefinitionValidator.validate(
                apiRequestFieldUpdateDto.getFieldCode(),
                apiRequestFieldUpdateDto.getFieldPath(),
                apiRequestFieldUpdateDto.getFieldType());
        if (originalField != null) {
            // 所属接口 apiId 为不可变父键：变更会导致旧接口的数据缓存失效不到位（W-03）
            ArgumentAssert.isTrue(Objects.equals(originalField.getApiId(), apiRequestFieldUpdateDto.getApiId()),
                    "API请求字段不允许变更所属接口");
        }
        Long apiId = apiRequestFieldUpdateDto.getApiId();
        long count = apiRequestFieldRepository.count(new LambdaQueryWrapper<ApiRequestField>()
                .ne(ApiRequestField::getId, apiRequestFieldUpdateDto.getId())
                .eq(ApiRequestField::getApiId, apiId)
                .eq(ApiRequestField::getFieldCode, apiRequestFieldUpdateDto.getFieldCode())
                .eq(ApiRequestField::getLocation, apiRequestFieldUpdateDto.getLocation()));
        ArgumentAssert.isTrue(count == 0, "资源入参字段【{}】重复", apiRequestFieldUpdateDto.getFieldCode());
        validateFieldHierarchy(
                apiRequestFieldUpdateDto.getId(),
                apiId,
                apiRequestFieldUpdateDto.getLocation(),
                apiRequestFieldUpdateDto.getFieldCode(),
                apiRequestFieldUpdateDto.getFieldPath(),
                apiRequestFieldUpdateDto.getFieldType());
    }

    private void validateFieldHierarchy(Long id,
                                        Long apiId,
                                        Integer location,
                                        String fieldCode,
                                        String fieldPath,
                                        String fieldType) {
        FieldDefinitionValidator.ParentField parentField = FieldDefinitionValidator.resolveParentField(fieldCode, fieldPath);
        if (parentField != null) {
            ArgumentAssert.isTrue(!FieldDefinitionValidator.isContainerFieldType(fieldType), "对象/集合子字段不能再配置为对象或数组");
            ApiRequestField parent = apiRequestFieldRepository.getOne(new LambdaQueryWrapper<ApiRequestField>()
                    .ne(id != null, ApiRequestField::getId, id)
                    .eq(ApiRequestField::getApiId, apiId)
                    .eq(ApiRequestField::getLocation, location)
                    .eq(ApiRequestField::getFieldCode, parentField.code())
                    .eq(ApiRequestField::getFieldPath, parentField.path())
                    .last("limit 1"));
            ArgumentAssert.notNull(parent, "资源入参字段【{}】的父字段【{}】不存在", fieldCode, parentField.code());
            ArgumentAssert.isTrue(FieldDefinitionValidator.isContainerFieldType(parent.getFieldType()),
                    "请求字段【{}】的父字段【{}】必须是对象或数组", fieldCode, parentField.code());
            return;
        }
        long childCount = apiRequestFieldRepository.count(new LambdaQueryWrapper<ApiRequestField>()
                .ne(id != null, ApiRequestField::getId, id)
                .eq(ApiRequestField::getApiId, apiId)
                .eq(ApiRequestField::getLocation, location)
                .likeRight(ApiRequestField::getFieldCode, fieldCode + ".")
                .likeRight(ApiRequestField::getFieldPath, fieldPath + "/"));
        ArgumentAssert.isTrue(childCount == 0 || FieldDefinitionValidator.isContainerFieldType(fieldType),
                "请求字段【{}】已有子字段，字段类型必须是对象或数组", fieldCode);
    }
}