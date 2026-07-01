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
import org.apollo.data.gateway.application.service.api.ApiModelService;
import org.apollo.data.gateway.domain.convert.api.ApiModelConvert;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelInfoDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiModelDataExportVO;
import org.apollo.data.gateway.domain.model.vo.api.ApiModelExportVO;
import org.apollo.data.gateway.domain.model.vo.api.ApiModelInfoVO;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ApiModelDataRepository;
import org.apollo.data.gateway.domain.repository.api.ApiModelRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.api.ApiModelData;
import org.apollo.data.gateway.infrastructure.entity.api.ApiModelInfo;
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
 * API模型 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApiModelServiceImpl implements ApiModelService {

    private static final String IMPORT_MODE_FULL_COVER = "FULL_COVER";

    private static final String IMPORT_MODE_UPDATE_COVER = "UPDATE_COVER";

    private final ApiModelRepository apiModelRepository;
    private final ApiModelDataRepository apiModelDataRepository;
    private final ApiRepository apiRepository;
    private final TransformTaskRepository transformTaskRepository;

    /**
     * 分页条件查询
     *
     * @param apiModelInfoDto: API模型DTO对象
     * @param page:            分页入参
     * @return Page<ApiModelVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<ApiModelInfoVO> page(Page<ApiModelInfo> page, ApiModelInfoDTO apiModelInfoDto) {
        queryPageCheck(apiModelInfoDto);
        ApiModelInfo apiModelInfo = convertPageQueryApiModel(apiModelInfoDto);
        QueryWrapper<ApiModelInfo> queryWrapper = new QueryWrapper<>(apiModelInfo);
        queryWrapper.lambda().eq(StringUtils.isNotBlank(apiModelInfoDto.getCode()), ApiModelInfo::getCode, apiModelInfoDto.getCode());
        queryWrapper.lambda().eq(StringUtils.isNotBlank(apiModelInfoDto.getType()), ApiModelInfo::getType, apiModelInfoDto.getType());
        buildPageQueryWrapper(apiModelInfo, queryWrapper);
        Page<ApiModelInfo> apiModelPage = apiModelRepository.page(page, queryWrapper);
        return assignment(convertApiModelVoPage(apiModelPage));
    }

    /**
     * 分页条件检查
     *
     * @param apiModelInfoDto: API模型DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(ApiModelInfoDTO apiModelInfoDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param apiModelInfoDto: API模型DTO对象
     * @return ApiModel
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiModelInfo convertPageQueryApiModel(ApiModelInfoDTO apiModelInfoDto) {
        return ApiModelConvert.INSTANCE.convertApiModel(apiModelInfoDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param apiModelInfo: API模型
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(ApiModelInfo apiModelInfo, QueryWrapper<ApiModelInfo> queryWrapper) {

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
        apiModelVOPage.getRecords().forEach(apiModelInfoVo -> {
        });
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
    private Page<ApiModelInfoVO> convertApiModelVoPage(Page<ApiModelInfo> page) {
        return ApiModelConvert.INSTANCE.convertApiModelVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param apiModelInfoDto: API模型DTO对象
     * @return List<ApiModelVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public List<ApiModelInfoVO> list(ApiModelInfoDTO apiModelInfoDto) {
        queryListCheck(apiModelInfoDto);
        ApiModelInfo apiModelInfo = convertApiModelListQuery(apiModelInfoDto);
        QueryWrapper<ApiModelInfo> queryWrapper = new QueryWrapper<>(apiModelInfo);
        buildListQueryWrapper(apiModelInfo, queryWrapper);
        List<ApiModelInfo> apiModelInfoList = apiModelRepository.list(queryWrapper);
        List<ApiModelInfoVO> apiModelInfoVoList = convertApiModelVoList(apiModelInfoList);
        return assignment(apiModelInfoVoList);
    }

    /**
     * 集合条件检查
     *
     * @param apiModelInfoDto: API模型DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(ApiModelInfoDTO apiModelInfoDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param apiModelInfoDto: API模型DTO对象
     * @return Page<ApiModel>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiModelInfo convertApiModelListQuery(ApiModelInfoDTO apiModelInfoDto) {
        return ApiModelConvert.INSTANCE.convertApiModel(apiModelInfoDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param apiModelInfo: API模型
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(ApiModelInfo apiModelInfo, QueryWrapper<ApiModelInfo> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param apiModelInfoList: API模型列表
     * @return List<ApiModelVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<ApiModelInfoVO> convertApiModelVoList(List<ApiModelInfo> apiModelInfoList) {
        return ApiModelConvert.INSTANCE.convertApiModelVoList(apiModelInfoList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param apiModelInfoVoList: API模型VO列表
     * @return List<ApiModel>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private List<ApiModelInfoVO> assignment(List<ApiModelInfoVO> apiModelInfoVoList) {
        apiModelInfoVoList.forEach(apiModelInfoVo -> {
        });
        return apiModelInfoVoList;
    }

    @Override
    public List<ApiModelInfoVO> apiModelFilterList(ApiModelInfoDTO apiModelInfoDto) {
        queryListCheck(apiModelInfoDto);
        ApiModelInfo apiModelInfo = convertApiModelListQuery(apiModelInfoDto);
        QueryWrapper<ApiModelInfo> queryWrapper = new QueryWrapper<>(apiModelInfo);
        buildListQueryWrapper(apiModelInfo, queryWrapper);
        queryWrapper.select("DISTINCT(code) as code", "name", "status");
        List<ApiModelInfo> apiModelInfoList = apiModelRepository.list(queryWrapper);
        return convertApiModelVoList(apiModelInfoList);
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
        ApiModelInfo apiModelInfo = apiModelRepository.getById(id);
        ApiModelInfoVO apiModelInfoVo = convertApiModelVo(apiModelInfo);
        return assignment(apiModelInfoVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param apiModelInfo: API模型
     * @return ApiModelVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiModelInfoVO convertApiModelVo(ApiModelInfo apiModelInfo) {
        return ApiModelConvert.INSTANCE.convertApiModelVo(apiModelInfo);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param apiModelInfoVo: API模型VO
     * @return ApiModel
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiModelInfoVO assignment(ApiModelInfoVO apiModelInfoVo) {
        return apiModelInfoVo;
    }

    /**
     * 新增API模型
     *
     * @param apiModelSaveDto API模型新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(ApiModelSaveDTO apiModelSaveDto) {
        saveCheck(apiModelSaveDto);
        ApiModelInfo apiModelInfo = convertApiModelSaveModel(apiModelSaveDto);
        return apiModelRepository.save(apiModelInfo);
    }

    /**
     * 保存检查
     *
     * @param apiModelSaveDto: API模型保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(ApiModelSaveDTO apiModelSaveDto) {
        long count = apiModelRepository.count(new LambdaQueryWrapper<ApiModelInfo>()
                .eq(ApiModelInfo::getType, apiModelSaveDto.getType())
                .eq(ApiModelInfo::getCode, apiModelSaveDto.getCode()));
        ArgumentAssert.isTrue(count == 0, "API模型编码重复");
    }

    /**
     * 新增模型转换
     *
     * @param apiModelSaveDto: API模型保存Dto
     * @return ApiModel
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiModelInfo convertApiModelSaveModel(ApiModelSaveDTO apiModelSaveDto) {
        return ApiModelConvert.INSTANCE.convertApiModel(apiModelSaveDto);
    }

    /**
     * 修改API模型
     *
     * @param apiModelUpdateDto API模型修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(ApiModelUpdateDTO apiModelUpdateDto) {
        updateCheck(apiModelUpdateDto);
        ApiModelInfo apiModelInfo = convertUpdateApiModelModel(apiModelUpdateDto);
        LambdaUpdateWrapper<ApiModelInfo> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(apiModelInfo, lambdaUpdateWrapper);
        return apiModelRepository.update(apiModelInfo, lambdaUpdateWrapper);
    }

    /**
     * 更新检查
     *
     * @param apiModelUpdateDto: API模型更新对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(ApiModelUpdateDTO apiModelUpdateDto) {
        long count = apiModelRepository.count(new LambdaQueryWrapper<ApiModelInfo>()
                .ne(ApiModelInfo::getId, apiModelUpdateDto.getId())
                .eq(ApiModelInfo::getType, apiModelUpdateDto.getType())
                .eq(ApiModelInfo::getCode, apiModelUpdateDto.getCode()));
        ArgumentAssert.isTrue(count == 0, "API模型编码重复");
    }

    /**
     * 构建修改条件
     *
     * @param apiModelInfo:  API模型
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(ApiModelInfo apiModelInfo, LambdaUpdateWrapper<ApiModelInfo> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(ApiModelInfo::getId, apiModelInfo.getId());
    }

    /**
     * 修改模型转换
     *
     * @param apiModelUpdateDto: API模型更新对象
     * @return ApiModel
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public ApiModelInfo convertUpdateApiModelModel(ApiModelUpdateDTO apiModelUpdateDto) {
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
        return apiModelRepository.removeById(id);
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
            clearCoveredApiModelData(importedData.apiModelInfoList());
        }
        if (CollectionUtils.isNotEmpty(importedData.apiModelInfoList())) {
            apiModelRepository.saveOrUpdateBatch(importedData.apiModelInfoList());
        }
        if (CollectionUtils.isNotEmpty(importedData.apiModelDataList())) {
            apiModelDataRepository.saveBatch(importedData.apiModelDataList());
        }
        return importedData.apiModelInfoList().size();
    }

    private ImportedApiModelData buildImportedApiModelData(List<ApiModelExportVO> apiModelExportList, boolean coverImport) {
        List<ApiModelInfo> apiModelInfoList = Lists.newArrayList();
        List<ApiModelData> apiModelDataList = Lists.newArrayList();
        for (ApiModelExportVO modelExportVo : apiModelExportList) {
            ArgumentAssert.notEmpty(modelExportVo.getType(), "模型类型不能为空");
            ArgumentAssert.notEmpty(modelExportVo.getCode(), "模型编码不能为空");
            Long modelId = resolveImportModelId(modelExportVo, coverImport);
            ApiModelInfo apiModelInfo = toImportedApiModelInfo(modelExportVo, modelId);
            apiModelInfoList.add(apiModelInfo);
            List<ApiModelDataExportVO> dataList = modelExportVo.getDataList();
            if (CollectionUtils.isEmpty(dataList)) {
                continue;
            }
            for (ApiModelDataExportVO dataExportVo : dataList) {
                apiModelDataList.add(toImportedApiModelData(dataExportVo, modelId));
            }
        }
        return new ImportedApiModelData(apiModelInfoList, apiModelDataList);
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
            ApiModelInfo matchedModel = apiModelRepository.getByCode(modelExportVo.getType(), modelExportVo.getCode());
            if (matchedModel != null) {
                return matchedModel.getId();
            }
        }
        return IdUtil.getSnowflakeNextId();
    }

    private ApiModelInfo toImportedApiModelInfo(ApiModelExportVO exportVo, Long modelId) {
        ApiModelInfo apiModelInfo = new ApiModelInfo();
        apiModelInfo.setId(modelId);
        apiModelInfo.setType(exportVo.getType());
        apiModelInfo.setCode(exportVo.getCode());
        apiModelInfo.setName(exportVo.getName());
        apiModelInfo.setDescription(exportVo.getDescription());
        apiModelInfo.setVersion(exportVo.getVersion());
        apiModelInfo.setStatus(exportVo.getStatus());
        return apiModelInfo;
    }

    private ApiModelData toImportedApiModelData(ApiModelDataExportVO exportVo, Long modelId) {
        ApiModelData apiModelData = new ApiModelData();
        apiModelData.setId(exportVo.getId() == null ? IdUtil.getSnowflakeNextId() : exportVo.getId());
        apiModelData.setModelId(modelId);
        apiModelData.setTags(exportVo.getTags());
        apiModelData.setDataType(exportVo.getDataType());
        apiModelData.setFieldCode(exportVo.getFieldCode());
        apiModelData.setFieldName(exportVo.getFieldName());
        apiModelData.setFieldType(exportVo.getFieldType());
        apiModelData.setFieldPath(exportVo.getFieldPath());
        apiModelData.setDefaultValue(exportVo.getDefaultValue());
        apiModelData.setDataFormat(exportVo.getDataFormat());
        apiModelData.setRequired(exportVo.getRequired());
        apiModelData.setMinimum(exportVo.getMinimum());
        apiModelData.setMinLength(exportVo.getMinLength());
        apiModelData.setMaximum(exportVo.getMaximum());
        apiModelData.setMaxLength(exportVo.getMaxLength());
        apiModelData.setEnumValues(exportVo.getEnumValues());
        apiModelData.setVersion(exportVo.getVersion());
        apiModelData.setStatus(exportVo.getStatus());
        return apiModelData;
    }

    private List<ApiModelDataExportVO> toApiModelDataExportVoList(List<ApiModelData> apiModelDataList) {
        if (CollectionUtils.isEmpty(apiModelDataList)) {
            return Lists.newArrayList();
        }
        return apiModelDataList.stream()
                .map(this::toApiModelDataExportVo)
                .collect(Collectors.toList());
    }

    private ApiModelDataExportVO toApiModelDataExportVo(ApiModelData apiModelData) {
        ApiModelDataExportVO exportVo = new ApiModelDataExportVO();
        exportVo.setId(apiModelData.getId());
        exportVo.setModelId(apiModelData.getModelId());
        exportVo.setTags(apiModelData.getTags());
        exportVo.setDataType(apiModelData.getDataType());
        exportVo.setFieldCode(apiModelData.getFieldCode());
        exportVo.setFieldName(apiModelData.getFieldName());
        exportVo.setFieldType(apiModelData.getFieldType());
        exportVo.setFieldPath(apiModelData.getFieldPath());
        exportVo.setDefaultValue(apiModelData.getDefaultValue());
        exportVo.setDataFormat(apiModelData.getDataFormat());
        exportVo.setRequired(apiModelData.getRequired());
        exportVo.setMinimum(apiModelData.getMinimum());
        exportVo.setMinLength(apiModelData.getMinLength());
        exportVo.setMaximum(apiModelData.getMaximum());
        exportVo.setMaxLength(apiModelData.getMaxLength());
        exportVo.setEnumValues(apiModelData.getEnumValues());
        exportVo.setVersion(apiModelData.getVersion());
        exportVo.setStatus(apiModelData.getStatus());
        return exportVo;
    }

    private void clearAllApiModelData() {
        apiModelDataRepository.remove(new LambdaQueryWrapper<ApiModelData>().isNotNull(ApiModelData::getId));
        apiModelRepository.remove(new LambdaQueryWrapper<ApiModelInfo>().isNotNull(ApiModelInfo::getId));
    }

    private void clearCoveredApiModelData(List<ApiModelInfo> apiModelInfoList) {
        if (CollectionUtils.isEmpty(apiModelInfoList)) {
            return;
        }
        List<Long> modelIdList = apiModelInfoList.stream()
                .map(ApiModelInfo::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        List<Long> matchedModelIdList = apiModelInfoList.stream()
                .map(apiModelInfo -> apiModelRepository.getByCode(apiModelInfo.getType(), apiModelInfo.getCode()))
                .filter(Objects::nonNull)
                .map(ApiModelInfo::getId)
                .toList();
        modelIdList.addAll(matchedModelIdList);
        modelIdList = modelIdList.stream().distinct().collect(Collectors.toList());
        if (CollectionUtils.isEmpty(modelIdList)) {
            return;
        }
        apiModelDataRepository.remove(new LambdaQueryWrapper<ApiModelData>().in(ApiModelData::getModelId, modelIdList));
        apiModelRepository.remove(new LambdaQueryWrapper<ApiModelInfo>().in(ApiModelInfo::getId, modelIdList));
    }

    private record ImportedApiModelData(List<ApiModelInfo> apiModelInfoList,
                                        List<ApiModelData> apiModelDataList) {
    }

    /**
     * Excel导出
     *
     * @param apiModelInfoDto API模型导出DTO
     * @param response        http response
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @SneakyThrows(IOException.class)
    public void exportData(ApiModelInfoDTO apiModelInfoDto, HttpServletResponse response) {
        queryListCheck(apiModelInfoDto);
        ApiModelInfo apiModelInfo = convertApiModelListQuery(apiModelInfoDto);
        QueryWrapper<ApiModelInfo> queryWrapper = new QueryWrapper<>(apiModelInfo);
        buildListQueryWrapper(apiModelInfo, queryWrapper);
        List<ApiModelInfo> apiModelInfoList = apiModelRepository.list(queryWrapper);
        // 查询模型数据列表
        List<Long> modelIdList = apiModelInfoList.stream().map(ApiModelInfo::getId).collect(Collectors.toList());
        Map<Long, List<ApiModelData>> apiModelDataMap = Map.of();
        if (CollectionUtils.isNotEmpty(modelIdList)) {
            List<ApiModelData> apiModelDataList = apiModelDataRepository.list(new LambdaQueryWrapper<ApiModelData>().in(ApiModelData::getModelId, modelIdList));
            apiModelDataMap = apiModelDataList.stream().collect(Collectors.groupingBy(ApiModelData::getModelId));
        }
        List<ApiModelExportVO> apiModelExportVoList = ApiModelConvert.INSTANCE.convertApiModelExportVoList(apiModelInfoList);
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
            String filename = "api_model_export_config_".concat(System.currentTimeMillis() + ".json");
            response.setHeader("Content-disposition", "attachment;filename=" + URLEncoder.encode(filename, StandardCharsets.UTF_8));
            outputStream = response.getOutputStream();
            int length;
            byte[] bs = new byte[1024];
            while ((length = inputStream.read(bs)) != -1) {
                outputStream.write(bs, 0, length);
            }
        } catch (IOException e) {
            log.error("导出API模型数据JSON失败：{}", e.getMessage());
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
        queryListCheck(apiModelInfoDto);
        ApiModelInfo apiModelInfo = convertApiModelListQuery(apiModelInfoDto);
        QueryWrapper<ApiModelInfo> queryWrapper = new QueryWrapper<>(apiModelInfo);
        buildListQueryWrapper(apiModelInfo, queryWrapper);
        List<ApiModelInfo> apiModelInfoList = apiModelRepository.list(queryWrapper);
        if (CollectionUtils.isEmpty(apiModelInfoList)) {
            return Boolean.TRUE;
        }
        List<String> modelCodes = apiModelInfoList.stream()
                .map(ApiModelInfo::getCode)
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
}
