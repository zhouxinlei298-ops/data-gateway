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
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.application.service.api.ApiModelDataService;
import org.apollo.data.gateway.domain.convert.api.ApiModelDataConvert;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelDataDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelDataSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelDataUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiModelDataVO;
import org.apollo.data.gateway.domain.repository.api.ApiModelDataRepository;
import org.apollo.data.gateway.domain.repository.api.ApiModelRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiModelData;
import org.apollo.data.gateway.infrastructure.entity.api.ApiModelInfo;
import org.apollo.data.gateway.infrastructure.framework.enums.MappingTypeEnum;
import org.apollo.data.gateway.infrastructure.utils.FieldDefinitionValidator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * API模型数据 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApiModelDataServiceImpl implements ApiModelDataService {

    private final ApiModelDataRepository apiModelDataRepository;
    private final ApiModelRepository apiModelRepository;

    /**
     * 分页条件查询
     *
     * @param apiModelDataDto: API模型数据DTO对象
     * @param page:            分页入参
     * @return Page<ApiModelDataVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<ApiModelDataVO> page(Page<ApiModelData> page, ApiModelDataDTO apiModelDataDto) {
        queryPageCheck(apiModelDataDto);
        ApiModelData apiModelData = convertPageQueryApiModelData(apiModelDataDto);
        QueryWrapper<ApiModelData> queryWrapper = new QueryWrapper<>();
        queryWrapper.lambda().eq(ApiModelData::getModelId, apiModelDataDto.getModelId());
        queryWrapper.lambda().eq(StringUtils.isNotBlank(apiModelDataDto.getDataType()), ApiModelData::getDataType, apiModelDataDto.getDataType());
        queryWrapper.lambda().eq(StringUtils.isNotBlank(apiModelDataDto.getFieldCode()), ApiModelData::getFieldCode, apiModelDataDto.getFieldCode());
        queryWrapper.lambda().eq(StringUtils.isNotBlank(apiModelDataDto.getFieldName()), ApiModelData::getFieldName, apiModelDataDto.getFieldName());
        buildPageQueryWrapper(apiModelData, queryWrapper);
        Page<ApiModelData> apiModelDataPage = apiModelDataRepository.page(page, queryWrapper);
        return assignment(convertApiModelDataVoPage(apiModelDataPage));
    }

    /**
     * 分页条件检查
     *
     * @param apiModelDataDto: API模型数据DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(ApiModelDataDTO apiModelDataDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param apiModelDataDto: API模型数据DTO对象
     * @return ApiModelData
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiModelData convertPageQueryApiModelData(ApiModelDataDTO apiModelDataDto) {
        return ApiModelDataConvert.INSTANCE.convertApiModelData(apiModelDataDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param apiModelData: API模型数据
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(ApiModelData apiModelData, QueryWrapper<ApiModelData> queryWrapper) {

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
        apiModelDataVOPage.getRecords().forEach(apiModelDataVO -> {
        });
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
    private Page<ApiModelDataVO> convertApiModelDataVoPage(Page<ApiModelData> page) {
        return ApiModelDataConvert.INSTANCE.convertApiModelDataVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param apiModelDataDto: API模型数据DTO对象
     * @return List<ApiModelDataVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public List<ApiModelDataVO> list(ApiModelDataDTO apiModelDataDto) {
        queryListCheck(apiModelDataDto);
        ApiModelData apiModelData = convertApiModelDataListQuery(apiModelDataDto);
        QueryWrapper<ApiModelData> queryWrapper = new QueryWrapper<>(apiModelData);
        buildListQueryWrapper(apiModelData, queryWrapper);
        List<ApiModelData> apiModelDataList = apiModelDataRepository.list(queryWrapper);
        List<ApiModelDataVO> apiModelDataVoList = convertApiModelDataVoList(apiModelDataList);
        return assignment(apiModelDataVoList);
    }

    /**
     * 集合条件检查
     *
     * @param apiModelDataDto: API模型数据DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(ApiModelDataDTO apiModelDataDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param apiModelDataDto: API模型数据DTO对象
     * @return Page<ApiModelData>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiModelData convertApiModelDataListQuery(ApiModelDataDTO apiModelDataDto) {
        return ApiModelDataConvert.INSTANCE.convertApiModelData(apiModelDataDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param apiModelData: API模型数据
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(ApiModelData apiModelData, QueryWrapper<ApiModelData> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param apiModelDataList: API模型数据列表
     * @return List<ApiModelDataVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<ApiModelDataVO> convertApiModelDataVoList(List<ApiModelData> apiModelDataList) {
        return ApiModelDataConvert.INSTANCE.convertApiModelDataVoList(apiModelDataList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param apiModelDataVoList: API模型数据VO列表
     * @return List<ApiModelData>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private List<ApiModelDataVO> assignment(List<ApiModelDataVO> apiModelDataVoList) {
        apiModelDataVoList.forEach(apiModelDataVO -> {
        });
        return apiModelDataVoList;
    }

    @Override
    public List<ApiModelDataVO> apiModelDataFilterList(ApiModelDataDTO apiModelDataDto) {
        String modelType = apiModelDataDto.getModelType();
        String modelCode = apiModelDataDto.getModelCode();
        if (StringUtils.isEmpty(modelType) || StringUtils.isEmpty(modelCode)) {
            return Lists.newArrayList();
        }
        ArgumentAssert.notEmpty(modelType, "API模型类型不能为空");
        ArgumentAssert.notEmpty(modelCode, "API模型编码不能为空");
        LambdaQueryWrapper<ApiModelInfo> modelInfoLambdaQueryWrapper = new LambdaQueryWrapper<ApiModelInfo>()
                .select(ApiModelInfo::getId)
                .eq(ApiModelInfo::getType, modelType)
                .eq(ApiModelInfo::getCode, modelCode)
                .last("limit 1");
        ApiModelInfo apiModelInfo = apiModelRepository.getOne(modelInfoLambdaQueryWrapper);
        ArgumentAssert.notNull(apiModelInfo, "API模型为空");
        QueryWrapper<ApiModelData> queryWrapper = new QueryWrapper<>();
        queryWrapper.lambda().eq(ApiModelData::getModelId, apiModelInfo.getId());
        if (StringUtils.isNotEmpty(apiModelDataDto.getDataType())) {
            queryWrapper.lambda().eq(ApiModelData::getDataType, apiModelDataDto.getDataType());
        }
        if (apiModelDataDto.getStatus() != null) {
            queryWrapper.lambda().eq(ApiModelData::getStatus, apiModelDataDto.getStatus());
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
                    "SELECT 1 FROM " + excludeTable + " f WHERE f.model_data_id = sys_api_model_data.id AND f.api_id = {0}"
            );

            Object[] params = new Object[]{apiId};

            if (StringUtils.isNotEmpty(fieldCode)) {
                notExistsSql.append(" AND f.field_code != {1}");
                params = new Object[]{apiId, fieldCode};
            }
            queryWrapper.notExists(notExistsSql.toString(), params);
        }
        List<ApiModelData> apiModelDataList = apiModelDataRepository.list(queryWrapper);
        List<ApiModelDataVO> apiModelDataVoList = convertApiModelDataVoList(apiModelDataList);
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
        ApiModelData apiModelData = apiModelDataRepository.getById(id);
        ApiModelDataVO apiModelDataVo = convertApiModelDataVo(apiModelData);
        return assignment(apiModelDataVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param apiModelData: API模型数据
     * @return ApiModelDataVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiModelDataVO convertApiModelDataVo(ApiModelData apiModelData) {
        return ApiModelDataConvert.INSTANCE.convertApiModelDataVo(apiModelData);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param apiModelDataVO: API模型数据VO
     * @return ApiModelData
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiModelDataVO assignment(ApiModelDataVO apiModelDataVO) {
        return apiModelDataVO;
    }

    /**
     * 新增API模型数据
     *
     * @param apiModelDataSaveDto API模型数据新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(ApiModelDataSaveDTO apiModelDataSaveDto) {
        saveCheck(apiModelDataSaveDto);
        ApiModelData apiModelData = convertApiModelDataSaveModel(apiModelDataSaveDto);
        return apiModelDataRepository.save(apiModelData);
    }

    /**
     * 保存检查
     *
     * @param apiModelDataSaveDto: API模型数据保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(ApiModelDataSaveDTO apiModelDataSaveDto) {
        FieldDefinitionValidator.validate(
                apiModelDataSaveDto.getFieldCode(),
                apiModelDataSaveDto.getFieldPath(),
                apiModelDataSaveDto.getFieldType());
        Long modelId = apiModelDataSaveDto.getModelId();
        long count = apiModelDataRepository.count(new LambdaQueryWrapper<ApiModelData>()
                .eq(ApiModelData::getModelId, modelId)
                .eq(ApiModelData::getDataType, apiModelDataSaveDto.getDataType())
                .eq(ApiModelData::getFieldCode, apiModelDataSaveDto.getFieldCode()));
        ArgumentAssert.isTrue(count == 0, "API模型字段重复");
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
     * @param apiModelDataSaveDto: API模型数据保存Dto
     * @return ApiModelData
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiModelData convertApiModelDataSaveModel(ApiModelDataSaveDTO apiModelDataSaveDto) {
        return ApiModelDataConvert.INSTANCE.convertApiModelData(apiModelDataSaveDto);
    }

    /**
     * 修改API模型数据
     *
     * @param apiModelDataUpdateDto API模型数据修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(ApiModelDataUpdateDTO apiModelDataUpdateDto) {
        updateCheck(apiModelDataUpdateDto);
        ApiModelData apiModelData = convertUpdateApiModelDataModel(apiModelDataUpdateDto);
        LambdaUpdateWrapper<ApiModelData> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(apiModelData, lambdaUpdateWrapper);
        return apiModelDataRepository.update(apiModelData, lambdaUpdateWrapper);
    }

    /**
     * 更新检查
     *
     * @param apiModelDataUpdateDto: API模型数据更新对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(ApiModelDataUpdateDTO apiModelDataUpdateDto) {
        FieldDefinitionValidator.validate(
                apiModelDataUpdateDto.getFieldCode(),
                apiModelDataUpdateDto.getFieldPath(),
                apiModelDataUpdateDto.getFieldType());
        Long modelId = apiModelDataUpdateDto.getModelId();
        long count = apiModelDataRepository.count(new LambdaQueryWrapper<ApiModelData>()
                .ne(ApiModelData::getId, apiModelDataUpdateDto.getId())
                .eq(ApiModelData::getModelId, modelId)
                .eq(ApiModelData::getDataType, apiModelDataUpdateDto.getDataType())
                .eq(ApiModelData::getFieldCode, apiModelDataUpdateDto.getFieldCode()));
        ArgumentAssert.isTrue(count == 0, "API模型字段重复");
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
            ApiModelData parent = apiModelDataRepository.getOne(new LambdaQueryWrapper<ApiModelData>()
                    .ne(id != null, ApiModelData::getId, id)
                    .eq(ApiModelData::getModelId, modelId)
                    .eq(ApiModelData::getDataType, dataType)
                    .eq(ApiModelData::getFieldCode, parentField.code())
                    .eq(ApiModelData::getFieldPath, parentField.path())
                    .last("limit 1"));
            ArgumentAssert.notNull(parent, "API模型字段【{}】的父字段【{}】不存在", fieldCode, parentField.code());
            ArgumentAssert.isTrue(FieldDefinitionValidator.isContainerFieldType(parent.getFieldType()),
                    "API模型字段【{}】的父字段【{}】必须是对象或数组", fieldCode, parentField.code());
            return;
        }
        long childCount = apiModelDataRepository.count(new LambdaQueryWrapper<ApiModelData>()
                .ne(id != null, ApiModelData::getId, id)
                .eq(ApiModelData::getModelId, modelId)
                .eq(ApiModelData::getDataType, dataType)
                .likeRight(ApiModelData::getFieldCode, fieldCode + ".")
                .likeRight(ApiModelData::getFieldPath, fieldPath + "/"));
        ArgumentAssert.isTrue(childCount == 0 || FieldDefinitionValidator.isContainerFieldType(fieldType),
                "API模型字段【{}】已有子字段，字段类型必须是对象或数组", fieldCode);
    }

    /**
     * 构建修改条件
     *
     * @param apiModelData:  API模型数据
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(ApiModelData apiModelData, LambdaUpdateWrapper<ApiModelData> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(ApiModelData::getId, apiModelData.getId());
    }

    /**
     * 修改模型转换
     *
     * @param apiModelDataUpdateDto: API模型数据更新对象
     * @return ApiModelData
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public ApiModelData convertUpdateApiModelDataModel(ApiModelDataUpdateDTO apiModelDataUpdateDto) {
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
        return apiModelDataRepository.removeById(id);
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
     * @param apiModelDataDto API模型数据导出DTO
     * @param response        http response
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public void exportData(ApiModelDataDTO apiModelDataDto, HttpServletResponse response) {

    }
}
