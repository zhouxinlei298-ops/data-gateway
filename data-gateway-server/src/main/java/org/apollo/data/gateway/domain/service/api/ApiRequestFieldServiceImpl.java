package org.apollo.data.gateway.domain.service.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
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
 * API请求字段定义 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApiRequestFieldServiceImpl implements ApiRequestFieldService {

    private final ApiRequestFieldRepository apiRequestFieldRepository;
    private final ApiRepository apiRepository;
    private final ModelScopeRefreshService modelScopeRefreshService;
    private final TransactionCacheEvictionSupport transactionCacheEvictionSupport;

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
        queryPageCheck(apiRequestFieldDto);
        ApiRequestField apiRequestField = convertPageQueryApiRequestField(apiRequestFieldDto);
        QueryWrapper<ApiRequestField> queryWrapper = new QueryWrapper<>(apiRequestField);
        buildPageQueryWrapper(apiRequestField, queryWrapper);
        Page<ApiRequestField> apiRequestFieldPage = apiRequestFieldRepository.page(page, queryWrapper);
        return assignment(convertApiRequestFieldVoPage(apiRequestFieldPage));
    }

    /**
     * 分页条件检查
     *
     * @param apiRequestFieldDto: API请求字段定义DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(ApiRequestFieldDTO apiRequestFieldDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param apiRequestFieldDto: API请求字段定义DTO对象
     * @return ApiRequestField
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiRequestField convertPageQueryApiRequestField(ApiRequestFieldDTO apiRequestFieldDto) {
        return ApiRequestFieldConvert.INSTANCE.convertApiRequestField(apiRequestFieldDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param apiRequestField: API请求字段定义
     * @param queryWrapper:    查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(ApiRequestField apiRequestField, QueryWrapper<ApiRequestField> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param apiRequestFieldVOPage: 分页显示VO
     * @return Page<ApiRequestField>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApiRequestFieldVO> assignment(Page<ApiRequestFieldVO> apiRequestFieldVOPage) {
        apiRequestFieldVOPage.getRecords().forEach(apiRequestFieldVO -> {
        });
        return apiRequestFieldVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<ApiRequestField>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApiRequestFieldVO> convertApiRequestFieldVoPage(Page<ApiRequestField> page) {
        return ApiRequestFieldConvert.INSTANCE.convertApiRequestFieldVoPage(page);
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
        queryListCheck(apiRequestFieldDto);
        ApiRequestField apiRequestField = convertApiRequestFieldListQuery(apiRequestFieldDto);
        QueryWrapper<ApiRequestField> queryWrapper = new QueryWrapper<>(apiRequestField);
        buildListQueryWrapper(apiRequestField, queryWrapper);
        List<ApiRequestField> apiRequestFieldList = apiRequestFieldRepository.list(queryWrapper);
        List<ApiRequestFieldVO> apiRequestFieldVoList = convertApiRequestFieldVoList(apiRequestFieldList);
        return assignment(apiRequestFieldVoList);
    }

    /**
     * 集合条件检查
     *
     * @param apiRequestFieldDto: API请求字段定义DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(ApiRequestFieldDTO apiRequestFieldDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param apiRequestFieldDto: API请求字段定义DTO对象
     * @return Page<ApiRequestField>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiRequestField convertApiRequestFieldListQuery(ApiRequestFieldDTO apiRequestFieldDto) {
        return ApiRequestFieldConvert.INSTANCE.convertApiRequestField(apiRequestFieldDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param apiRequestField: API请求字段定义
     * @param queryWrapper:    查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(ApiRequestField apiRequestField, QueryWrapper<ApiRequestField> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param apiRequestFieldList: API请求字段定义列表
     * @return List<ApiRequestFieldVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<ApiRequestFieldVO> convertApiRequestFieldVoList(List<ApiRequestField> apiRequestFieldList) {
        return ApiRequestFieldConvert.INSTANCE.convertApiRequestFieldVoList(apiRequestFieldList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param apiRequestFieldVoList: API请求字段定义VO列表
     * @return List<ApiRequestField>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private List<ApiRequestFieldVO> assignment(List<ApiRequestFieldVO> apiRequestFieldVoList) {
        apiRequestFieldVoList.forEach(apiRequestFieldVO -> {
        });
        return apiRequestFieldVoList;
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
        ApiRequestField apiRequestField = apiRequestFieldRepository.getById(id);
        ApiRequestFieldVO apiRequestFieldVo = convertApiRequestFieldVo(apiRequestField);
        return assignment(apiRequestFieldVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param apiRequestField: API请求字段定义
     * @return ApiRequestFieldVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiRequestFieldVO convertApiRequestFieldVo(ApiRequestField apiRequestField) {
        return ApiRequestFieldConvert.INSTANCE.convertApiRequestFieldVo(apiRequestField);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param apiRequestFieldVO: API请求字段定义VO
     * @return ApiRequestField
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiRequestFieldVO assignment(ApiRequestFieldVO apiRequestFieldVO) {
        return apiRequestFieldVO;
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
        saveCheck(apiRequestFieldSaveDto);
        ApiRequestField apiRequestField = convertApiRequestFieldSaveModel(apiRequestFieldSaveDto);
        transactionCacheEvictionSupport.evictAfterCommit("保存API请求字段后清理API数据缓存",
                () -> apiRepository.clearApiDataCache(apiRequestField.getApiId()));
        boolean saved = apiRequestFieldRepository.save(apiRequestField);
        if (saved) {
            modelScopeRefreshService.refreshModelDataScopeByField(apiRequestField.getApiId(), apiRequestField.getModelDataId());
        }
        return saved;
    }

    /**
     * 保存检查
     *
     * @param apiRequestFieldSaveDto: API请求字段定义保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(ApiRequestFieldSaveDTO apiRequestFieldSaveDto) {
        FieldDefinitionValidator.validate(
                apiRequestFieldSaveDto.getFieldCode(),
                apiRequestFieldSaveDto.getFieldPath(),
                apiRequestFieldSaveDto.getFieldType());
        long count = apiRequestFieldRepository.count(new LambdaQueryWrapper<ApiRequestField>()
                .eq(ApiRequestField::getApiId, apiRequestFieldSaveDto.getApiId())
                .eq(ApiRequestField::getFieldCode, apiRequestFieldSaveDto.getFieldCode())
                .eq(ApiRequestField::getLocation, apiRequestFieldSaveDto.getLocation()));
        ArgumentAssert.isTrue(count == 0, "请求字段【{}】重复", apiRequestFieldSaveDto.getFieldCode());
        validateFieldHierarchy(
                null,
                apiRequestFieldSaveDto.getApiId(),
                apiRequestFieldSaveDto.getLocation(),
                apiRequestFieldSaveDto.getFieldCode(),
                apiRequestFieldSaveDto.getFieldPath(),
                apiRequestFieldSaveDto.getFieldType());
    }

    /**
     * 新增模型转换
     *
     * @param apiRequestFieldSaveDto: API请求字段定义保存Dto
     * @return ApiRequestField
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiRequestField convertApiRequestFieldSaveModel(ApiRequestFieldSaveDTO apiRequestFieldSaveDto) {
        return ApiRequestFieldConvert.INSTANCE.convertApiRequestField(apiRequestFieldSaveDto);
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
        ApiRequestField originalField = apiRequestFieldRepository.getById(apiRequestFieldUpdateDto.getId());
        updateCheck(apiRequestFieldUpdateDto, originalField);
        ApiRequestField apiRequestField = convertUpdateApiRequestFieldModel(apiRequestFieldUpdateDto);
        LambdaUpdateWrapper<ApiRequestField> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(apiRequestField, lambdaUpdateWrapper);
        boolean updated = apiRequestFieldRepository.update(apiRequestField, lambdaUpdateWrapper);
        if (updated) {
            Long apiId = apiRequestField.getApiId();
            transactionCacheEvictionSupport.evictAfterCommit("更新API请求字段后清理API数据缓存",
                    () -> apiRepository.clearApiDataCache(apiId));
            modelScopeRefreshService.refreshModelDataScopeByField(apiId, apiRequestField.getModelDataId());
            if (originalField != null) {
                modelScopeRefreshService.pruneModelDataScope(originalField.getApiId(), originalField.getModelDataId());
            }
        }
        return updated;
    }

    /**
     * 更新检查
     *
     * @param apiRequestFieldUpdateDto: API请求字段定义更新对象
     * @param originalField:            更新前的API请求字段定义
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(ApiRequestFieldUpdateDTO apiRequestFieldUpdateDto, ApiRequestField originalField) {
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
        ArgumentAssert.isTrue(count == 0, "请求字段【{}】重复", apiRequestFieldUpdateDto.getFieldCode());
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
            ArgumentAssert.notNull(parent, "请求字段【{}】的父字段【{}】不存在", fieldCode, parentField.code());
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

    /**
     * 构建修改条件
     *
     * @param apiRequestField: API请求字段定义
     * @param updateWrapper:   更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(ApiRequestField apiRequestField, LambdaUpdateWrapper<ApiRequestField> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(ApiRequestField::getId, apiRequestField.getId());
    }

    /**
     * 修改模型转换
     *
     * @param apiRequestFieldUpdateDto: API请求字段定义更新对象
     * @return ApiRequestField
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public ApiRequestField convertUpdateApiRequestFieldModel(ApiRequestFieldUpdateDTO apiRequestFieldUpdateDto) {
        ArgumentAssert.notNull(apiRequestFieldUpdateDto.getId(), "id不能为空");
        return ApiRequestFieldConvert.INSTANCE.convertApiRequestField(apiRequestFieldUpdateDto);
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
        ApiRequestField apiRequestField = apiRequestFieldRepository.getById(id);
        ArgumentAssert.notNull(apiRequestField, "API请求字段定义不存在，无法删除");
        transactionCacheEvictionSupport.evictAfterCommit("删除API请求字段后清理API数据缓存",
                () -> apiRepository.clearApiDataCache(apiRequestField.getApiId()));
        boolean removed = apiRequestFieldRepository.removeById(id);
        if (removed) {
            modelScopeRefreshService.pruneModelDataScope(apiRequestField.getApiId(), apiRequestField.getModelDataId());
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
     * @param apiRequestFieldDto API请求字段定义导出DTO
     * @param response           http response
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public void exportData(ApiRequestFieldDTO apiRequestFieldDto, HttpServletResponse response) {

    }
}
