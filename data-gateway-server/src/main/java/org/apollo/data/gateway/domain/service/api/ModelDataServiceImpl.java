package org.apollo.data.gateway.domain.service.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.google.common.collect.Lists;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.application.service.api.ModelDataScopeRepository;
import org.apollo.data.gateway.application.service.api.ModelDataService;
import org.apollo.data.gateway.domain.convert.ModelDataScopeConvert;
import org.apollo.data.gateway.domain.convert.api.ApiModelDataConvert;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelDataDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelDataSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelDataUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiModelDataVO;
import org.apollo.data.gateway.domain.model.vo.api.ModelDataScopeVO;
import org.apollo.data.gateway.domain.repository.api.ModelDataRepository;
import org.apollo.data.gateway.domain.repository.api.ModelRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Model;
import org.apollo.data.gateway.infrastructure.entity.api.ModelData;
import org.apollo.data.gateway.infrastructure.entity.api.ModelDataScope;
import org.apollo.data.gateway.infrastructure.framework.enums.MappingTypeEnum;
import org.apollo.data.gateway.infrastructure.utils.FieldDefinitionValidator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * <p>
 * 模型数据 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ModelDataServiceImpl implements ModelDataService {

    private final ModelDataRepository modelDataRepository;
    private final ModelRepository modelRepository;
    private final ModelDataScopeRepository modelDataScopeRepository;

    /**
     * 分页条件查询
     *
     * @param apiModelDataDto: 模型数据DTO对象
     * @param page:            分页入参
     * @return Page<ApiModelDataVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<ApiModelDataVO> page(Page<ModelData> page, ApiModelDataDTO apiModelDataDto) {
        queryPageCheck(apiModelDataDto);
        ModelData modelData = convertPageQueryApiModelData(apiModelDataDto);
        QueryWrapper<ModelData> queryWrapper = new QueryWrapper<>();
        queryWrapper.lambda().eq(ModelData::getModelId, apiModelDataDto.getModelId());
        queryWrapper.lambda().eq(StringUtils.isNotBlank(apiModelDataDto.getDataType()), ModelData::getDataType, apiModelDataDto.getDataType());
        queryWrapper.lambda().eq(StringUtils.isNotBlank(apiModelDataDto.getFieldCode()), ModelData::getFieldCode, apiModelDataDto.getFieldCode());
        queryWrapper.lambda().eq(StringUtils.isNotBlank(apiModelDataDto.getFieldName()), ModelData::getFieldName, apiModelDataDto.getFieldName());
        buildPageQueryWrapper(modelData, queryWrapper);
        Page<ModelData> apiModelDataPage = modelDataRepository.page(page, queryWrapper);
        return assignment(convertApiModelDataVoPage(apiModelDataPage));
    }

    /**
     * 分页条件检查
     *
     * @param apiModelDataDto: 模型数据DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(ApiModelDataDTO apiModelDataDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param apiModelDataDto: 模型数据DTO对象
     * @return ApiModelData
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ModelData convertPageQueryApiModelData(ApiModelDataDTO apiModelDataDto) {
        return ApiModelDataConvert.INSTANCE.convertApiModelData(apiModelDataDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param modelData:    模型数据
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(ModelData modelData, QueryWrapper<ModelData> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param apiModelDataVOPage: 分页显示VO
     * @return Page<ApiModelData>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApiModelDataVO> assignment(Page<ApiModelDataVO> apiModelDataVOPage) {
        fillTenantScopeList(apiModelDataVOPage.getRecords());
        return apiModelDataVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<ApiModelData>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApiModelDataVO> convertApiModelDataVoPage(Page<ModelData> page) {
        return ApiModelDataConvert.INSTANCE.convertApiModelDataVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param apiModelDataDto: 模型数据DTO对象
     * @return List<ApiModelDataVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public List<ApiModelDataVO> list(ApiModelDataDTO apiModelDataDto) {
        queryListCheck(apiModelDataDto);
        ModelData modelData = convertApiModelDataListQuery(apiModelDataDto);
        QueryWrapper<ModelData> queryWrapper = new QueryWrapper<>(modelData);
        buildListQueryWrapper(modelData, queryWrapper);
        List<ModelData> modelDataList = modelDataRepository.list(queryWrapper);
        List<ApiModelDataVO> apiModelDataVoList = convertApiModelDataVoList(modelDataList);
        return assignment(apiModelDataVoList);
    }

    /**
     * 集合条件检查
     *
     * @param apiModelDataDto: 模型数据DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(ApiModelDataDTO apiModelDataDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param apiModelDataDto: 模型数据DTO对象
     * @return Page<ApiModelData>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ModelData convertApiModelDataListQuery(ApiModelDataDTO apiModelDataDto) {
        return ApiModelDataConvert.INSTANCE.convertApiModelData(apiModelDataDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param modelData:    模型数据
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(ModelData modelData, QueryWrapper<ModelData> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param modelDataList: 模型数据列表
     * @return List<ApiModelDataVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<ApiModelDataVO> convertApiModelDataVoList(List<ModelData> modelDataList) {
        return ApiModelDataConvert.INSTANCE.convertApiModelDataVoList(modelDataList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param apiModelDataVoList: 模型数据VO列表
     * @return List<ApiModelData>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private List<ApiModelDataVO> assignment(List<ApiModelDataVO> apiModelDataVoList) {
        fillTenantScopeList(apiModelDataVoList);
        return apiModelDataVoList;
    }

    @Override
    public List<ApiModelDataVO> apiModelDataFilterList(ApiModelDataDTO apiModelDataDto) {
        String modelType = apiModelDataDto.getModelType();
        String modelCode = apiModelDataDto.getModelCode();
        if (StringUtils.isEmpty(modelType) || StringUtils.isEmpty(modelCode)) {
            return Lists.newArrayList();
        }
        ArgumentAssert.notEmpty(modelType, "模型类型不能为空");
        ArgumentAssert.notEmpty(modelCode, "模型编码不能为空");
        LambdaQueryWrapper<Model> modelInfoLambdaQueryWrapper = new LambdaQueryWrapper<Model>()
                .select(Model::getId)
                .eq(Model::getType, modelType)
                .eq(Model::getCode, modelCode)
                .last("limit 1");
        Model model = modelRepository.getOne(modelInfoLambdaQueryWrapper);
        ArgumentAssert.notNull(model, "模型为空");
        QueryWrapper<ModelData> queryWrapper = new QueryWrapper<>();
        queryWrapper.lambda().eq(ModelData::getModelId, model.getId());
        if (StringUtils.isNotEmpty(apiModelDataDto.getDataType())) {
            queryWrapper.lambda().eq(ModelData::getDataType, apiModelDataDto.getDataType());
        }
        if (apiModelDataDto.getStatus() != null) {
            queryWrapper.lambda().eq(ModelData::getStatus, apiModelDataDto.getStatus());
        }
        Long apiId = apiModelDataDto.getApiId();
        String apiSource = apiModelDataDto.getApiSource();
        MappingTypeEnum apiSourceEnum = MappingTypeEnum.get(apiSource);
        String fieldCode = apiModelDataDto.getFieldCode();

        if (apiId != null && apiSourceEnum != null) {
            String excludeTable = apiSourceEnum == MappingTypeEnum.REQUEST
                    ? "sys_api_request_field"
                    : "sys_api_response_field";

            // 使用 NOT EXISTS（性能最优）
            StringBuilder notExistsSql = new StringBuilder(
                    "SELECT 1 FROM " + excludeTable + " f WHERE f.model_data_id = sys_model_data.id AND f.api_id = {0}"
            );

            Object[] params = new Object[]{apiId};

            if (StringUtils.isNotEmpty(fieldCode)) {
                notExistsSql.append(" AND f.field_code != {1}");
                params = new Object[]{apiId, fieldCode};
            }
            queryWrapper.notExists(notExistsSql.toString(), params);
        }
        List<ModelData> modelDataList = modelDataRepository.list(queryWrapper);
        List<ApiModelDataVO> apiModelDataVoList = convertApiModelDataVoList(modelDataList);
        return assignment(apiModelDataVoList);
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return ApiModelDataVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public ApiModelDataVO getById(Long id) {
        ModelData modelData = modelDataRepository.getById(id);
        ApiModelDataVO apiModelDataVo = convertApiModelDataVo(modelData);
        return assignment(apiModelDataVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param modelData: 模型数据
     * @return ApiModelDataVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiModelDataVO convertApiModelDataVo(ModelData modelData) {
        return ApiModelDataConvert.INSTANCE.convertApiModelDataVo(modelData);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param apiModelDataVO: 模型数据VO
     * @return ApiModelData
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiModelDataVO assignment(ApiModelDataVO apiModelDataVO) {
        if (apiModelDataVO == null) {
            return null;
        }
        fillTenantScopeList(List.of(apiModelDataVO));
        return apiModelDataVO;
    }

    private void fillTenantScopeList(List<ApiModelDataVO> apiModelDataVoList) {
        if (CollectionUtils.isEmpty(apiModelDataVoList)) {
            return;
        }
        List<Long> modelDataIdList = apiModelDataVoList.stream()
                .map(ApiModelDataVO::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (CollectionUtils.isEmpty(modelDataIdList)) {
            return;
        }
        List<ModelDataScope> modelDataScopeList = modelDataScopeRepository.list(new LambdaQueryWrapper<ModelDataScope>()
                .in(ModelDataScope::getModelDataId, modelDataIdList));
        Map<Long, List<ModelDataScopeVO>> modelDataScopeMap = ModelDataScopeConvert.INSTANCE.convertModelDataScopeVoList(modelDataScopeList)
                .stream()
                .collect(Collectors.groupingBy(ModelDataScopeVO::getModelDataId));
        apiModelDataVoList.forEach(apiModelDataVo ->
                apiModelDataVo.setTenantScopeList(modelDataScopeMap.getOrDefault(apiModelDataVo.getId(), Lists.newArrayList())));
    }

    /**
     * 新增模型数据
     *
     * @param apiModelDataSaveDto 模型数据新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(ApiModelDataSaveDTO apiModelDataSaveDto) {
        saveCheck(apiModelDataSaveDto);
        ModelData modelData = convertApiModelDataSaveModel(apiModelDataSaveDto);
        return modelDataRepository.save(modelData);
    }

    /**
     * 保存检查
     *
     * @param apiModelDataSaveDto: 模型数据保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(ApiModelDataSaveDTO apiModelDataSaveDto) {
        FieldDefinitionValidator.validate(
                apiModelDataSaveDto.getFieldCode(),
                apiModelDataSaveDto.getFieldPath(),
                apiModelDataSaveDto.getFieldType());
        Long modelId = apiModelDataSaveDto.getModelId();
        long count = modelDataRepository.count(new LambdaQueryWrapper<ModelData>()
                .eq(ModelData::getModelId, modelId)
                .eq(ModelData::getDataType, apiModelDataSaveDto.getDataType())
                .eq(ModelData::getFieldCode, apiModelDataSaveDto.getFieldCode()));
        ArgumentAssert.isTrue(count == 0, "模型字段重复");
        validateFieldHierarchy(
                null,
                modelId,
                apiModelDataSaveDto.getDataType(),
                apiModelDataSaveDto.getFieldCode(),
                apiModelDataSaveDto.getFieldPath(),
                apiModelDataSaveDto.getFieldType());
    }

    /**
     * 新增模型转换
     *
     * @param apiModelDataSaveDto: 模型数据保存Dto
     * @return ApiModelData
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ModelData convertApiModelDataSaveModel(ApiModelDataSaveDTO apiModelDataSaveDto) {
        return ApiModelDataConvert.INSTANCE.convertApiModelData(apiModelDataSaveDto);
    }

    /**
     * 修改模型数据
     *
     * @param apiModelDataUpdateDto 模型数据修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(ApiModelDataUpdateDTO apiModelDataUpdateDto) {
        updateCheck(apiModelDataUpdateDto);
        ModelData modelData = convertUpdateApiModelDataModel(apiModelDataUpdateDto);
        LambdaUpdateWrapper<ModelData> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(modelData, lambdaUpdateWrapper);
        return modelDataRepository.update(modelData, lambdaUpdateWrapper);
    }

    /**
     * 更新检查
     *
     * @param apiModelDataUpdateDto: 模型数据更新对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(ApiModelDataUpdateDTO apiModelDataUpdateDto) {
        FieldDefinitionValidator.validate(
                apiModelDataUpdateDto.getFieldCode(),
                apiModelDataUpdateDto.getFieldPath(),
                apiModelDataUpdateDto.getFieldType());
        Long modelId = apiModelDataUpdateDto.getModelId();
        long count = modelDataRepository.count(new LambdaQueryWrapper<ModelData>()
                .ne(ModelData::getId, apiModelDataUpdateDto.getId())
                .eq(ModelData::getModelId, modelId)
                .eq(ModelData::getDataType, apiModelDataUpdateDto.getDataType())
                .eq(ModelData::getFieldCode, apiModelDataUpdateDto.getFieldCode()));
        ArgumentAssert.isTrue(count == 0, "模型字段重复");
        validateFieldHierarchy(
                apiModelDataUpdateDto.getId(),
                modelId,
                apiModelDataUpdateDto.getDataType(),
                apiModelDataUpdateDto.getFieldCode(),
                apiModelDataUpdateDto.getFieldPath(),
                apiModelDataUpdateDto.getFieldType());
    }

    private void validateFieldHierarchy(Long id,
                                        Long modelId,
                                        String dataType,
                                        String fieldCode,
                                        String fieldPath,
                                        String fieldType) {
        FieldDefinitionValidator.ParentField parentField = FieldDefinitionValidator.resolveParentField(fieldCode, fieldPath);
        if (parentField != null) {
            ArgumentAssert.isTrue(!FieldDefinitionValidator.isContainerFieldType(fieldType), "对象/集合子字段不能再配置为对象或数组");
            ModelData parent = modelDataRepository.getOne(new LambdaQueryWrapper<ModelData>()
                    .ne(id != null, ModelData::getId, id)
                    .eq(ModelData::getModelId, modelId)
                    .eq(ModelData::getDataType, dataType)
                    .eq(ModelData::getFieldCode, parentField.code())
                    .eq(ModelData::getFieldPath, parentField.path())
                    .last("limit 1"));
            ArgumentAssert.notNull(parent, "模型字段【{}】的父字段【{}】不存在", fieldCode, parentField.code());
            ArgumentAssert.isTrue(FieldDefinitionValidator.isContainerFieldType(parent.getFieldType()),
                    "模型字段【{}】的父字段【{}】必须是对象或数组", fieldCode, parentField.code());
            return;
        }
        long childCount = modelDataRepository.count(new LambdaQueryWrapper<ModelData>()
                .ne(id != null, ModelData::getId, id)
                .eq(ModelData::getModelId, modelId)
                .eq(ModelData::getDataType, dataType)
                .likeRight(ModelData::getFieldCode, fieldCode + ".")
                .likeRight(ModelData::getFieldPath, fieldPath + "/"));
        ArgumentAssert.isTrue(childCount == 0 || FieldDefinitionValidator.isContainerFieldType(fieldType),
                "模型字段【{}】已有子字段，字段类型必须是对象或数组", fieldCode);
    }

    /**
     * 构建修改条件
     *
     * @param modelData:     模型数据
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(ModelData modelData, LambdaUpdateWrapper<ModelData> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(ModelData::getId, modelData.getId());
    }

    /**
     * 修改模型转换
     *
     * @param apiModelDataUpdateDto: 模型数据更新对象
     * @return ApiModelData
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public ModelData convertUpdateApiModelDataModel(ApiModelDataUpdateDTO apiModelDataUpdateDto) {
        ArgumentAssert.notNull(apiModelDataUpdateDto.getId(), "id不能为空");
        return ApiModelDataConvert.INSTANCE.convertApiModelData(apiModelDataUpdateDto);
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
        ModelData modelData = modelDataRepository.getById(id);
        ArgumentAssert.notNull(modelData, "模型数据不存在，无法删除");
        long scopeCount = modelDataScopeRepository.count(new LambdaQueryWrapper<ModelDataScope>()
                .eq(ModelDataScope::getModelDataId, id));
        String fieldName = StringUtils.defaultIfBlank(modelData.getFieldName(), modelData.getFieldCode());
        ArgumentAssert.isTrue(scopeCount == 0, "模型数据【{}】已被租户绑定或使用，不允许删除", fieldName);
        return modelDataRepository.removeById(id);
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
     * @param apiModelDataDto 模型数据导出DTO
     * @param response        http response
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public void exportData(ApiModelDataDTO apiModelDataDto, HttpServletResponse response) {

    }
}
