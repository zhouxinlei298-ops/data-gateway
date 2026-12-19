package org.apollo.data.gateway.domain.service.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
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
import org.apollo.data.gateway.infrastructure.utils.FieldDefinitionValidator;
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
 * API响应字段定义 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApiResponseFieldServiceImpl implements ApiResponseFieldService {

    private final ApiResponseFieldRepository apiResponseFieldRepository;
    private final ApiRepository apiRepository;
    private final ModelScopeRefreshService modelScopeRefreshService;
    private final TransactionCacheEvictionSupport transactionCacheEvictionSupport;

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
        queryPageCheck(apiResponseFieldDto);
        ApiResponseField apiResponseField = convertPageQueryApiResponseField(apiResponseFieldDto);
        QueryWrapper<ApiResponseField> queryWrapper = new QueryWrapper<>(apiResponseField);
        buildPageQueryWrapper(apiResponseField, queryWrapper);
        Page<ApiResponseField> apiResponseFieldPage = apiResponseFieldRepository.page(page, queryWrapper);
        return assignment(convertApiResponseFieldVoPage(apiResponseFieldPage));
    }

    /**
     * 分页条件检查
     *
     * @param apiResponseFieldDto: API响应字段定义DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(ApiResponseFieldDTO apiResponseFieldDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param apiResponseFieldDto: API响应字段定义DTO对象
     * @return ApiResponseField
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiResponseField convertPageQueryApiResponseField(ApiResponseFieldDTO apiResponseFieldDto) {
        return ApiResponseFieldConvert.INSTANCE.convertApiResponseField(apiResponseFieldDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param apiResponseField: API响应字段定义
     * @param queryWrapper:     查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(ApiResponseField apiResponseField, QueryWrapper<ApiResponseField> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param apiResponseFieldVOPage: 分页显示VO
     * @return Page<ApiResponseField>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApiResponseFieldVO> assignment(Page<ApiResponseFieldVO> apiResponseFieldVOPage) {
        apiResponseFieldVOPage.getRecords().forEach(apiResponseFieldVO -> {
        });
        return apiResponseFieldVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<ApiResponseField>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApiResponseFieldVO> convertApiResponseFieldVoPage(Page<ApiResponseField> page) {
        return ApiResponseFieldConvert.INSTANCE.convertApiResponseFieldVoPage(page);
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
        queryListCheck(apiResponseFieldDto);
        ApiResponseField apiResponseField = convertApiResponseFieldListQuery(apiResponseFieldDto);
        QueryWrapper<ApiResponseField> queryWrapper = new QueryWrapper<>(apiResponseField);
        buildListQueryWrapper(apiResponseField, queryWrapper);
        List<ApiResponseField> apiResponseFieldList = apiResponseFieldRepository.list(queryWrapper);
        List<ApiResponseFieldVO> apiResponseFieldVoList = convertApiResponseFieldVoList(apiResponseFieldList);
        return assignment(apiResponseFieldVoList);
    }

    /**
     * 集合条件检查
     *
     * @param apiResponseFieldDto: API响应字段定义DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(ApiResponseFieldDTO apiResponseFieldDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param apiResponseFieldDto: API响应字段定义DTO对象
     * @return Page<ApiResponseField>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiResponseField convertApiResponseFieldListQuery(ApiResponseFieldDTO apiResponseFieldDto) {
        return ApiResponseFieldConvert.INSTANCE.convertApiResponseField(apiResponseFieldDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param apiResponseField: API响应字段定义
     * @param queryWrapper:     查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(ApiResponseField apiResponseField, QueryWrapper<ApiResponseField> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param apiResponseFieldList: API响应字段定义列表
     * @return List<ApiResponseFieldVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<ApiResponseFieldVO> convertApiResponseFieldVoList(List<ApiResponseField> apiResponseFieldList) {
        return ApiResponseFieldConvert.INSTANCE.convertApiResponseFieldVoList(apiResponseFieldList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param apiResponseFieldVoList: API响应字段定义VO列表
     * @return List<ApiResponseField>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private List<ApiResponseFieldVO> assignment(List<ApiResponseFieldVO> apiResponseFieldVoList) {
        apiResponseFieldVoList.forEach(apiResponseFieldVO -> {
        });
        return apiResponseFieldVoList;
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
        ApiResponseField apiResponseField = apiResponseFieldRepository.getById(id);
        ApiResponseFieldVO apiResponseFieldVo = convertApiResponseFieldVo(apiResponseField);
        return assignment(apiResponseFieldVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param apiResponseField: API响应字段定义
     * @return ApiResponseFieldVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiResponseFieldVO convertApiResponseFieldVo(ApiResponseField apiResponseField) {
        return ApiResponseFieldConvert.INSTANCE.convertApiResponseFieldVo(apiResponseField);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param apiResponseFieldVO: API响应字段定义VO
     * @return ApiResponseField
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiResponseFieldVO assignment(ApiResponseFieldVO apiResponseFieldVO) {
        return apiResponseFieldVO;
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
        saveCheck(apiResponseFieldSaveDto);
        ApiResponseField apiResponseField = convertApiResponseFieldSaveModel(apiResponseFieldSaveDto);
        transactionCacheEvictionSupport.evictAfterCommit("保存API响应字段后清理API数据缓存",
                () -> apiRepository.clearApiDataCache(apiResponseField.getApiId()));
        boolean saved = apiResponseFieldRepository.save(apiResponseField);
        if (saved) {
            modelScopeRefreshService.refreshModelDataScopeByField(apiResponseField.getApiId(), apiResponseField.getModelDataId());
        }
        return saved;
    }

    /**
     * 保存检查
     *
     * @param apiResponseFieldSaveDto: API响应字段定义保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(ApiResponseFieldSaveDTO apiResponseFieldSaveDto) {
        FieldDefinitionValidator.validate(
                apiResponseFieldSaveDto.getFieldCode(),
                apiResponseFieldSaveDto.getFieldPath(),
                apiResponseFieldSaveDto.getFieldType());
        Long apiId = apiResponseFieldSaveDto.getApiId();
        long count = apiResponseFieldRepository.count(new LambdaQueryWrapper<ApiResponseField>()
                .eq(ApiResponseField::getApiId, apiId)
                .eq(ApiResponseField::getFieldCode, apiResponseFieldSaveDto.getFieldCode()));
        ArgumentAssert.isTrue(count == 0, "响应字段【{}】重复", apiResponseFieldSaveDto.getFieldCode());
        validateFieldHierarchy(
                null,
                apiId,
                apiResponseFieldSaveDto.getFieldCode(),
                apiResponseFieldSaveDto.getFieldPath(),
                apiResponseFieldSaveDto.getFieldType());
    }

    /**
     * 新增模型转换
     *
     * @param apiResponseFieldSaveDto: API响应字段定义保存Dto
     * @return ApiResponseField
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiResponseField convertApiResponseFieldSaveModel(ApiResponseFieldSaveDTO apiResponseFieldSaveDto) {
        return ApiResponseFieldConvert.INSTANCE.convertApiResponseField(apiResponseFieldSaveDto);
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
        ApiResponseField originalField = apiResponseFieldRepository.getById(apiResponseFieldUpdateDto.getId());
        updateCheck(apiResponseFieldUpdateDto, originalField);
        ApiResponseField apiResponseField = convertUpdateApiResponseFieldModel(apiResponseFieldUpdateDto);
        LambdaUpdateWrapper<ApiResponseField> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(apiResponseField, lambdaUpdateWrapper);
        transactionCacheEvictionSupport.evictAfterCommit("更新API响应字段后清理API数据缓存",
                () -> apiRepository.clearApiDataCache(apiResponseField.getApiId()));
        boolean updated = apiResponseFieldRepository.update(apiResponseField, lambdaUpdateWrapper);
        if (updated) {
            modelScopeRefreshService.refreshModelDataScopeByField(apiResponseField.getApiId(), apiResponseField.getModelDataId());
            if (originalField != null) {
                modelScopeRefreshService.pruneModelDataScope(originalField.getApiId(), originalField.getModelDataId());
            }
        }
        return updated;
    }

    /**
     * 更新检查
     *
     * @param apiResponseFieldUpdateDto: API响应字段定义更新对象
     * @param originalField:             更新前的API响应字段定义
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(ApiResponseFieldUpdateDTO apiResponseFieldUpdateDto, ApiResponseField originalField) {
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
        ArgumentAssert.isTrue(count == 0, "响应字段【{}】重复", apiResponseFieldUpdateDto.getFieldCode());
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
            ArgumentAssert.notNull(parent, "响应字段【{}】的父字段【{}】不存在", fieldCode, parentField.code());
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

    /**
     * 构建修改条件
     *
     * @param apiResponseField: API响应字段定义
     * @param updateWrapper:    更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(ApiResponseField apiResponseField, LambdaUpdateWrapper<ApiResponseField> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(ApiResponseField::getId, apiResponseField.getId());
    }

    /**
     * 修改模型转换
     *
     * @param apiResponseFieldUpdateDto: API响应字段定义更新对象
     * @return ApiResponseField
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public ApiResponseField convertUpdateApiResponseFieldModel(ApiResponseFieldUpdateDTO apiResponseFieldUpdateDto) {
        ArgumentAssert.notNull(apiResponseFieldUpdateDto.getId(), "id不能为空");
        return ApiResponseFieldConvert.INSTANCE.convertApiResponseField(apiResponseFieldUpdateDto);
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
        ApiResponseField apiResponseField = apiResponseFieldRepository.getById(id);
        ArgumentAssert.notNull(apiResponseField, "API响应字段定义不存在，无法删除");
        apiRepository.clearApiDataCache(apiResponseField.getApiId());
        boolean removed = apiResponseFieldRepository.removeById(id);
        if (removed) {
            modelScopeRefreshService.pruneModelDataScope(apiResponseField.getApiId(), apiResponseField.getModelDataId());
        }
        return removed;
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
}
