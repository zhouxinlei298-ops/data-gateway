package org.apollo.data.gateway.domain.service.api;

import cn.hutool.core.io.IoUtil;
import cn.hutool.core.util.IdUtil;
import com.alibaba.fastjson.JSONArray;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.json.JsonUtils;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.google.common.collect.Lists;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.compress.utils.FileNameUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.http.entity.ContentType;
import org.apollo.data.gateway.application.service.api.ModelScopeRepository;
import org.apollo.data.gateway.application.service.api.ModelService;
import org.apollo.data.gateway.domain.convert.ModelScopeConvert;
import org.apollo.data.gateway.domain.convert.api.ApiModelConvert;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelInfoDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiModelDataExportVO;
import org.apollo.data.gateway.domain.model.vo.api.ApiModelExportVO;
import org.apollo.data.gateway.domain.model.vo.api.ApiModelInfoVO;
import org.apollo.data.gateway.domain.model.vo.api.ModelScopeVO;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ModelDataRepository;
import org.apollo.data.gateway.domain.repository.api.ModelRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.api.Model;
import org.apollo.data.gateway.infrastructure.entity.api.ModelData;
import org.apollo.data.gateway.infrastructure.entity.api.ModelScope;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * <p>
 * 模型 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ModelServiceImpl implements ModelService {

    private static final String IMPORT_MODE_FULL_COVER = "FULL_COVER";

    private static final String IMPORT_MODE_UPDATE_COVER = "UPDATE_COVER";

    private final ModelRepository modelRepository;
    private final ModelDataRepository modelDataRepository;
    private final ModelScopeRepository modelScopeRepository;
    private final ApiRepository apiRepository;
    private final TransformTaskRepository transformTaskRepository;

    /**
     * 分页条件查询
     *
     * @param apiModelInfoDto: 模型DTO对象
     * @param page:            分页入参
     * @return Page<ApiModelVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<ApiModelInfoVO> page(Page<Model> page, ApiModelInfoDTO apiModelInfoDto) {
        queryPageCheck(apiModelInfoDto);
        Model model = convertPageQueryApiModel(apiModelInfoDto);
        QueryWrapper<Model> queryWrapper = new QueryWrapper<>(model);
        queryWrapper.lambda().eq(StringUtils.isNotBlank(apiModelInfoDto.getCode()), Model::getCode, apiModelInfoDto.getCode());
        queryWrapper.lambda().eq(StringUtils.isNotBlank(apiModelInfoDto.getType()), Model::getType, apiModelInfoDto.getType());
        buildPageQueryWrapper(model, queryWrapper);
        Page<Model> apiModelPage = modelRepository.page(page, queryWrapper);
        return assignment(convertApiModelVoPage(apiModelPage));
    }

    /**
     * 分页条件检查
     *
     * @param apiModelInfoDto: 模型DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(ApiModelInfoDTO apiModelInfoDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param apiModelInfoDto: 模型DTO对象
     * @return ApiModel
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Model convertPageQueryApiModel(ApiModelInfoDTO apiModelInfoDto) {
        return ApiModelConvert.INSTANCE.convertApiModel(apiModelInfoDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param model:        模型
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(Model model, QueryWrapper<Model> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param apiModelVOPage: 分页显示VO
     * @return Page<ApiModel>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApiModelInfoVO> assignment(Page<ApiModelInfoVO> apiModelVOPage) {
        fillTenantScopeList(apiModelVOPage.getRecords());
        return apiModelVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<ApiModel>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApiModelInfoVO> convertApiModelVoPage(Page<Model> page) {
        return ApiModelConvert.INSTANCE.convertApiModelVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param apiModelInfoDto: 模型DTO对象
     * @return List<ApiModelVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public List<ApiModelInfoVO> list(ApiModelInfoDTO apiModelInfoDto) {
        queryListCheck(apiModelInfoDto);
        Model model = convertApiModelListQuery(apiModelInfoDto);
        QueryWrapper<Model> queryWrapper = new QueryWrapper<>(model);
        buildListQueryWrapper(model, queryWrapper);
        List<Model> modelList = modelRepository.list(queryWrapper);
        List<ApiModelInfoVO> apiModelInfoVoList = convertApiModelVoList(modelList);
        return assignment(apiModelInfoVoList);
    }

    /**
     * 集合条件检查
     *
     * @param apiModelInfoDto: 模型DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(ApiModelInfoDTO apiModelInfoDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param apiModelInfoDto: 模型DTO对象
     * @return Page<ApiModel>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Model convertApiModelListQuery(ApiModelInfoDTO apiModelInfoDto) {
        return ApiModelConvert.INSTANCE.convertApiModel(apiModelInfoDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param model:        模型
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(Model model, QueryWrapper<Model> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param modelList: 模型列表
     * @return List<ApiModelVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<ApiModelInfoVO> convertApiModelVoList(List<Model> modelList) {
        return ApiModelConvert.INSTANCE.convertApiModelVoList(modelList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param apiModelInfoVoList: 模型VO列表
     * @return List<ApiModel>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private List<ApiModelInfoVO> assignment(List<ApiModelInfoVO> apiModelInfoVoList) {
        fillTenantScopeList(apiModelInfoVoList);
        return apiModelInfoVoList;
    }

    @Override
    public List<ApiModelInfoVO> apiModelFilterList(ApiModelInfoDTO apiModelInfoDto) {
        queryListCheck(apiModelInfoDto);
        Model model = convertApiModelListQuery(apiModelInfoDto);
        QueryWrapper<Model> queryWrapper = new QueryWrapper<>(model);
        buildListQueryWrapper(model, queryWrapper);
        queryWrapper.select("DISTINCT(code) as code", "name", "status");
        List<Model> modelList = modelRepository.list(queryWrapper);
        return convertApiModelVoList(modelList);
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return ApiModelVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public ApiModelInfoVO getById(Long id) {
        Model model = modelRepository.getById(id);
        ApiModelInfoVO apiModelInfoVo = convertApiModelVo(model);
        return assignment(apiModelInfoVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param model: 模型
     * @return ApiModelVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiModelInfoVO convertApiModelVo(Model model) {
        return ApiModelConvert.INSTANCE.convertApiModelVo(model);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param apiModelInfoVo: 模型VO
     * @return ApiModel
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiModelInfoVO assignment(ApiModelInfoVO apiModelInfoVo) {
        if (apiModelInfoVo == null) {
            return null;
        }
        fillTenantScopeList(List.of(apiModelInfoVo));
        return apiModelInfoVo;
    }

    private void fillTenantScopeList(List<ApiModelInfoVO> apiModelInfoVoList) {
        if (CollectionUtils.isEmpty(apiModelInfoVoList)) {
            return;
        }
        List<Long> modelIdList = apiModelInfoVoList.stream()
                .map(ApiModelInfoVO::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (CollectionUtils.isEmpty(modelIdList)) {
            return;
        }
        List<ModelScope> modelScopeList = modelScopeRepository.list(new LambdaQueryWrapper<ModelScope>()
                .in(ModelScope::getModelId, modelIdList));
        Map<Long, List<ModelScopeVO>> modelScopeMap = ModelScopeConvert.INSTANCE.convertModelScopeVoList(modelScopeList)
                .stream()
                .collect(Collectors.groupingBy(ModelScopeVO::getModelId));
        apiModelInfoVoList.forEach(apiModelInfoVo ->
                apiModelInfoVo.setTenantScopeList(modelScopeMap.getOrDefault(apiModelInfoVo.getId(), Lists.newArrayList())));
    }

    /**
     * 新增模型
     *
     * @param apiModelSaveDto 模型新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(ApiModelSaveDTO apiModelSaveDto) {
        saveCheck(apiModelSaveDto);
        Model model = convertApiModelSaveModel(apiModelSaveDto);
        return modelRepository.save(model);
    }

    /**
     * 保存检查
     *
     * @param apiModelSaveDto: 模型保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(ApiModelSaveDTO apiModelSaveDto) {
        long count = modelRepository.count(new LambdaQueryWrapper<Model>()
                .eq(Model::getType, apiModelSaveDto.getType())
                .eq(Model::getCode, apiModelSaveDto.getCode()));
        ArgumentAssert.isTrue(count == 0, "模型编码重复");
    }

    /**
     * 新增模型转换
     *
     * @param apiModelSaveDto: 模型保存Dto
     * @return ApiModel
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Model convertApiModelSaveModel(ApiModelSaveDTO apiModelSaveDto) {
        return ApiModelConvert.INSTANCE.convertApiModel(apiModelSaveDto);
    }

    /**
     * 修改模型
     *
     * @param apiModelUpdateDto 模型修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(ApiModelUpdateDTO apiModelUpdateDto) {
        updateCheck(apiModelUpdateDto);
        Model model = convertUpdateApiModelModel(apiModelUpdateDto);
        LambdaUpdateWrapper<Model> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(model, lambdaUpdateWrapper);
        return modelRepository.update(model, lambdaUpdateWrapper);
    }

    /**
     * 更新检查
     *
     * @param apiModelUpdateDto: 模型更新对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(ApiModelUpdateDTO apiModelUpdateDto) {
        long count = modelRepository.count(new LambdaQueryWrapper<Model>()
                .ne(Model::getId, apiModelUpdateDto.getId())
                .eq(Model::getType, apiModelUpdateDto.getType())
                .eq(Model::getCode, apiModelUpdateDto.getCode()));
        ArgumentAssert.isTrue(count == 0, "模型编码重复");
    }

    /**
     * 构建修改条件
     *
     * @param model:         模型
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(Model model, LambdaUpdateWrapper<Model> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(Model::getId, model.getId());
    }

    /**
     * 修改模型转换
     *
     * @param apiModelUpdateDto: 模型更新对象
     * @return ApiModel
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public Model convertUpdateApiModelModel(ApiModelUpdateDTO apiModelUpdateDto) {
        ArgumentAssert.notNull(apiModelUpdateDto.getId(), "id不能为空");
        return ApiModelConvert.INSTANCE.convertApiModel(apiModelUpdateDto);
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
        Model model = modelRepository.getById(id);
        ArgumentAssert.notNull(model, "模型不存在，无法删除");
        long scopeCount = modelScopeRepository.count(new LambdaQueryWrapper<ModelScope>()
                .eq(ModelScope::getModelId, id));
        String modelName = StringUtils.defaultIfBlank(model.getName(), model.getCode());
        ArgumentAssert.isTrue(scopeCount == 0, "模型【{}】已被租户绑定或使用，不允许删除", modelName);
        return modelRepository.removeById(id);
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
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public Integer importExcel(MultipartFile multipartFile, String importMode) throws IOException {
        if (StringUtils.isBlank(importMode)) {
            importMode = IMPORT_MODE_FULL_COVER;
        }
        ArgumentAssert.isTrue(IMPORT_MODE_FULL_COVER.equals(importMode) || IMPORT_MODE_UPDATE_COVER.equals(importMode), "导入方式不正确");
        String originalFilename = multipartFile.getOriginalFilename();
        String extension = FileNameUtils.getExtension(originalFilename);
        ArgumentAssert.isTrue("json".equals(extension), "不是json文件,校验失败");
        String apiModelJson = IoUtil.read(multipartFile.getInputStream(), StandardCharsets.UTF_8);
        List<ApiModelExportVO> apiModelExportList = JSONArray.parseArray(apiModelJson, ApiModelExportVO.class);
        ImportedApiModelData importedData = buildImportedApiModelData(apiModelExportList, IMPORT_MODE_UPDATE_COVER.equals(importMode));
        if (IMPORT_MODE_FULL_COVER.equals(importMode)) {
            clearAllApiModelData();
        }
        if (IMPORT_MODE_UPDATE_COVER.equals(importMode)) {
            clearCoveredApiModelData(importedData.modelList());
        }
        if (CollectionUtils.isNotEmpty(importedData.modelList())) {
            modelRepository.saveOrUpdateBatch(importedData.modelList());
        }
        if (CollectionUtils.isNotEmpty(importedData.modelDataList())) {
            modelDataRepository.saveBatch(importedData.modelDataList());
        }
        return importedData.modelList().size();
    }

    private ImportedApiModelData buildImportedApiModelData(List<ApiModelExportVO> apiModelExportList, boolean coverImport) {
        List<Model> modelList = Lists.newArrayList();
        List<ModelData> modelDataList = Lists.newArrayList();
        for (ApiModelExportVO modelExportVo : apiModelExportList) {
            ArgumentAssert.notEmpty(modelExportVo.getType(), "模型类型不能为空");
            ArgumentAssert.notEmpty(modelExportVo.getCode(), "模型编码不能为空");
            Long modelId = resolveImportModelId(modelExportVo, coverImport);
            Model model = toImportedApiModelInfo(modelExportVo, modelId);
            modelList.add(model);
            List<ApiModelDataExportVO> dataList = modelExportVo.getDataList();
            if (CollectionUtils.isEmpty(dataList)) {
                continue;
            }
            for (ApiModelDataExportVO dataExportVo : dataList) {
                modelDataList.add(toImportedApiModelData(dataExportVo, modelId));
            }
        }
        return new ImportedApiModelData(modelList, modelDataList);
    }

    private Long resolveImportModelId(ApiModelExportVO modelExportVo, boolean coverImport) {
        if (modelExportVo.getId() != null) {
            return modelExportVo.getId();
        }
        if (CollectionUtils.isNotEmpty(modelExportVo.getDataList())) {
            Long dataModelId = modelExportVo.getDataList().stream()
                    .map(ApiModelDataExportVO::getModelId)
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElse(null);
            if (dataModelId != null) {
                return dataModelId;
            }
        }
        if (coverImport) {
            Model matchedModel = modelRepository.getByCode(modelExportVo.getType(), modelExportVo.getCode());
            if (matchedModel != null) {
                return matchedModel.getId();
            }
        }
        return IdUtil.getSnowflakeNextId();
    }

    private Model toImportedApiModelInfo(ApiModelExportVO exportVo, Long modelId) {
        Model model = new Model();
        model.setId(modelId);
        model.setType(exportVo.getType());
        model.setCode(exportVo.getCode());
        model.setName(exportVo.getName());
        model.setDescription(exportVo.getDescription());
        model.setVersion(exportVo.getVersion());
        model.setStatus(exportVo.getStatus());
        return model;
    }

    private ModelData toImportedApiModelData(ApiModelDataExportVO exportVo, Long modelId) {
        ModelData modelData = new ModelData();
        modelData.setId(exportVo.getId() == null ? IdUtil.getSnowflakeNextId() : exportVo.getId());
        modelData.setModelId(modelId);
        modelData.setTags(exportVo.getTags());
        modelData.setDataType(exportVo.getDataType());
        modelData.setFieldCode(exportVo.getFieldCode());
        modelData.setFieldName(exportVo.getFieldName());
        modelData.setFieldType(exportVo.getFieldType());
        modelData.setFieldPath(exportVo.getFieldPath());
        modelData.setDefaultValue(exportVo.getDefaultValue());
        modelData.setDataFormat(exportVo.getDataFormat());
        modelData.setRequired(exportVo.getRequired());
        modelData.setMinimum(exportVo.getMinimum());
        modelData.setMinLength(exportVo.getMinLength());
        modelData.setMaximum(exportVo.getMaximum());
        modelData.setMaxLength(exportVo.getMaxLength());
        modelData.setEnumValues(exportVo.getEnumValues());
        modelData.setVersion(exportVo.getVersion());
        modelData.setStatus(exportVo.getStatus());
        return modelData;
    }

    private List<ApiModelDataExportVO> toApiModelDataExportVoList(List<ModelData> modelDataList) {
        if (CollectionUtils.isEmpty(modelDataList)) {
            return Lists.newArrayList();
        }
        return modelDataList.stream()
                .map(this::toApiModelDataExportVo)
                .collect(Collectors.toList());
    }

    private ApiModelDataExportVO toApiModelDataExportVo(ModelData modelData) {
        ApiModelDataExportVO exportVo = new ApiModelDataExportVO();
        exportVo.setId(modelData.getId());
        exportVo.setModelId(modelData.getModelId());
        exportVo.setTags(modelData.getTags());
        exportVo.setDataType(modelData.getDataType());
        exportVo.setFieldCode(modelData.getFieldCode());
        exportVo.setFieldName(modelData.getFieldName());
        exportVo.setFieldType(modelData.getFieldType());
        exportVo.setFieldPath(modelData.getFieldPath());
        exportVo.setDefaultValue(modelData.getDefaultValue());
        exportVo.setDataFormat(modelData.getDataFormat());
        exportVo.setRequired(modelData.getRequired());
        exportVo.setMinimum(modelData.getMinimum());
        exportVo.setMinLength(modelData.getMinLength());
        exportVo.setMaximum(modelData.getMaximum());
        exportVo.setMaxLength(modelData.getMaxLength());
        exportVo.setEnumValues(modelData.getEnumValues());
        exportVo.setVersion(modelData.getVersion());
        exportVo.setStatus(modelData.getStatus());
        return exportVo;
    }

    private void clearAllApiModelData() {
        modelDataRepository.remove(new LambdaQueryWrapper<ModelData>().isNotNull(ModelData::getId));
        modelRepository.remove(new LambdaQueryWrapper<Model>().isNotNull(Model::getId));
    }

    private void clearCoveredApiModelData(List<Model> modelList) {
        if (CollectionUtils.isEmpty(modelList)) {
            return;
        }
        List<Long> modelIdList = modelList.stream()
                .map(Model::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        List<Long> matchedModelIdList = modelList.stream()
                .map(apiModelInfo -> modelRepository.getByCode(apiModelInfo.getType(), apiModelInfo.getCode()))
                .filter(Objects::nonNull)
                .map(Model::getId)
                .toList();
        modelIdList.addAll(matchedModelIdList);
        modelIdList = modelIdList.stream().distinct().collect(Collectors.toList());
        if (CollectionUtils.isEmpty(modelIdList)) {
            return;
        }
        modelDataRepository.remove(new LambdaQueryWrapper<ModelData>().in(ModelData::getModelId, modelIdList));
        modelRepository.remove(new LambdaQueryWrapper<Model>().in(Model::getId, modelIdList));
    }

    /**
     * Excel导出
     *
     * @param apiModelInfoDto 模型导出DTO
     * @param response        http response
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @SneakyThrows(IOException.class)
    public void exportData(ApiModelInfoDTO apiModelInfoDto, HttpServletResponse response) {
        queryListCheck(apiModelInfoDto);
        Model model = convertApiModelListQuery(apiModelInfoDto);
        QueryWrapper<Model> queryWrapper = new QueryWrapper<>(model);
        buildListQueryWrapper(model, queryWrapper);
        List<Model> modelList = modelRepository.list(queryWrapper);
        // 查询模型数据列表
        List<Long> modelIdList = modelList.stream().map(Model::getId).collect(Collectors.toList());
        Map<Long, List<ModelData>> apiModelDataMap = Map.of();
        if (CollectionUtils.isNotEmpty(modelIdList)) {
            List<ModelData> modelDataList = modelDataRepository.list(new LambdaQueryWrapper<ModelData>().in(ModelData::getModelId, modelIdList));
            apiModelDataMap = modelDataList.stream().collect(Collectors.groupingBy(ModelData::getModelId));
        }
        List<ApiModelExportVO> apiModelExportVoList = ApiModelConvert.INSTANCE.convertApiModelExportVoList(modelList);
        for (ApiModelExportVO apiModelExportVo : apiModelExportVoList) {
            List<ApiModelDataExportVO> dataExportVoList = toApiModelDataExportVoList(apiModelDataMap.get(apiModelExportVo.getId()));
            apiModelExportVo.setDataList(dataExportVoList);
        }
        String json = JsonUtils.getJson().toJsonPretty(apiModelExportVoList);
        InputStream inputStream = IoUtil.toUtf8Stream(json);
        ServletOutputStream outputStream = null;
        try {
            // 清空response
            response.reset();
            response.setContentType(ContentType.APPLICATION_OCTET_STREAM.getMimeType());
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            String filename = "model_export_config_".concat(System.currentTimeMillis() + ".json");
            response.setHeader("Content-disposition", "attachment;filename=" + URLEncoder.encode(filename, StandardCharsets.UTF_8));
            outputStream = response.getOutputStream();
            int length;
            byte[] bs = new byte[1024];
            while ((length = inputStream.read(bs)) != -1) {
                outputStream.write(bs, 0, length);
            }
        } catch (IOException e) {
            log.error("导出模型数据JSON失败：{}", e.getMessage());
        } finally {
            if (Objects.nonNull(outputStream)) {
                outputStream.close();
            }
            if (Objects.nonNull(inputStream)) {
                inputStream.close();
            }
        }
    }

    @Override
    public boolean refreshCache(ApiModelInfoDTO apiModelInfoDto) {
        List<Model> modelList = modelRepository.list();
        if (CollectionUtils.isEmpty(modelList)) {
            return Boolean.TRUE;
        }
        List<String> modelCodes = modelList.stream()
                .map(Model::getCode)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(modelCodes)) {
            return Boolean.TRUE;
        }
        List<Api> apiList = apiRepository.list(new LambdaQueryWrapper<Api>().in(Api::getModelCode, modelCodes));
        for (Api api : apiList) {
            apiRepository.clearApiDataCache(api.getId());
            apiRepository.getApiByModelCode(api.getAppId(), api.getModelCode());
            apiRepository.getApiDataByModelCode(api.getAppId(), api.getModelCode());
        }
        List<TransformTask> taskList = transformTaskRepository.list(new LambdaQueryWrapper<TransformTask>().in(TransformTask::getSourceModelCode, modelCodes));
        for (TransformTask task : taskList) {
            transformTaskRepository.clearTransformTaskListCache(task.getSourceAppId(), task.getSourceModelCode());
            transformTaskRepository.listByAppIdAndModelCode(task.getSourceAppId(), task.getSourceModelCode());
        }
        return Boolean.TRUE;
    }

    private record ImportedApiModelData(List<Model> modelList,
                                        List<ModelData> modelDataList) {
    }
}
