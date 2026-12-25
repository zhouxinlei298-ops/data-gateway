package org.apollo.data.gateway.domain.service.api;

import cn.hutool.core.io.IoUtil;
import cn.hutool.core.util.IdUtil;
import com.alibaba.fastjson.JSONArray;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.lock.annotation.DistributedLock;
import com.google.common.collect.Lists;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.compress.utils.FileNameUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.application.service.api.ModelScopeRepository;
import org.apollo.data.gateway.application.service.api.ModelDataScopeRepository;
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
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTaskNodeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTriggerRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.framework.enums.ImportModeEnum;
import org.apollo.data.gateway.infrastructure.entity.api.Model;
import org.apollo.data.gateway.infrastructure.entity.api.ModelData;
import org.apollo.data.gateway.infrastructure.entity.api.ModelDataScope;
import org.apollo.data.gateway.infrastructure.entity.api.ModelScope;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;
import org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockFailureStrategy;
import org.apollo.data.gateway.infrastructure.framework.web.JsonExportResponseWriter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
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



    private final ModelRepository modelRepository;
    private final ModelDataRepository modelDataRepository;
    private final ModelScopeRepository modelScopeRepository;
    private final ModelDataScopeRepository modelDataScopeRepository;
    private final ApiRepository apiRepository;
    private final TransformTaskRepository transformTaskRepository;
    private final WorkflowTaskNodeRepository workflowTaskNodeRepository;
    private final WorkflowTriggerRepository workflowTriggerRepository;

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
    @DistributedLock(
            name = "model-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).MODEL",
            expire = 30_000,
            acquireTimeout = 3_000,
            failureStrategy = ManagementLockFailureStrategy.class
    )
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
    @DistributedLock(
            name = "model-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).MODEL",
            expire = 30_000,
            acquireTimeout = 3_000,
            failureStrategy = ManagementLockFailureStrategy.class
    )
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(ApiModelUpdateDTO apiModelUpdateDto) {
        Model originalModel = modelRepository.getById(apiModelUpdateDto.getId());
        updateCheck(apiModelUpdateDto, originalModel);
        Model model = convertUpdateApiModelModel(apiModelUpdateDto);
        LambdaUpdateWrapper<Model> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(model, lambdaUpdateWrapper);
        return modelRepository.update(model, lambdaUpdateWrapper);
    }

    /**
     * 更新检查
     *
     * @param apiModelUpdateDto: 模型更新对象
     * @param originalModel:     更新前的模型记录
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(ApiModelUpdateDTO apiModelUpdateDto, Model originalModel) {
        long count = modelRepository.count(new LambdaQueryWrapper<Model>()
                .ne(Model::getId, apiModelUpdateDto.getId())
                .eq(Model::getType, apiModelUpdateDto.getType())
                .eq(Model::getCode, apiModelUpdateDto.getCode()));
        ArgumentAssert.isTrue(count == 0, "模型编码重复");
        if (originalModel != null
                && (!Objects.equals(originalModel.getType(), apiModelUpdateDto.getType())
                || !Objects.equals(originalModel.getCode(), apiModelUpdateDto.getCode()))) {
            // 模型类型/编码是API、转换任务、工作流的引用键（W-12）：被引用时保持不变，避免悬空引用静默断链
            ArgumentAssert.isTrue(!isModelReferenced(originalModel.getCode()),
                    "数据模型【{}/{}】已被数据资源、转换任务或工作流引用，不允许修改应用类型或模型编码，请先解除引用",
                    originalModel.getType(), originalModel.getCode());
        }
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
    @DistributedLock(
            name = "model-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).MODEL",
            expire = 30_000,
            acquireTimeout = 3_000,
            failureStrategy = ManagementLockFailureStrategy.class
    )
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        Model model = modelRepository.getById(id);
        ArgumentAssert.notNull(model, "数据模型不存在，无法删除");
        long scopeCount = modelScopeRepository.count(new LambdaQueryWrapper<ModelScope>()
                .eq(ModelScope::getModelId, id));
        String modelName = StringUtils.defaultIfBlank(model.getName(), model.getCode());
        ArgumentAssert.isTrue(scopeCount == 0, "数据模型【{}】已被租户绑定或使用，不允许删除", modelName);
        // 模型是API/转换任务/工作流的引用键（W-04）：被引用或仍有模型数据时不允许删除，避免悬空引用与孤儿数据
        ArgumentAssert.isTrue(!isModelReferenced(model.getCode()),
                "模型【{}】已被API、转换任务或工作流引用，不允许删除，请先解除引用", modelName);
        long modelDataCount = modelDataRepository.count(new LambdaQueryWrapper<ModelData>()
                .eq(ModelData::getModelId, id));
        ArgumentAssert.isTrue(modelDataCount == 0,
                "数据模型【{}】仍存在数据元，不允许删除，请先清理数据元", modelName);
        return modelRepository.removeById(id);
    }

    /**
     * 判断模型编码是否仍被 API、转换任务（源/目标）、工作流节点或触发器引用。
     * <p>工作流节点与触发器按模型编码全局路由（无 appId 维度），编码变更后工作流会静默停摆。</p>
     *
     * @param modelCode 模型编码
     * @return 存在任一引用时返回 true
     */
    private boolean isModelReferenced(String modelCode) {
        long apiCount = apiRepository.count(new LambdaQueryWrapper<Api>()
                .eq(Api::getModelCode, modelCode));
        if (apiCount > 0) {
            return true;
        }
        long sourceTaskCount = transformTaskRepository.count(new LambdaQueryWrapper<TransformTask>()
                .eq(TransformTask::getSourceModelCode, modelCode));
        if (sourceTaskCount > 0) {
            return true;
        }
        long targetTaskCount = transformTaskRepository.count(new LambdaQueryWrapper<TransformTask>()
                .eq(TransformTask::getTargetModelCode, modelCode));
        if (targetTaskCount > 0) {
            return true;
        }
        long nodeCount = workflowTaskNodeRepository.count(new LambdaQueryWrapper<WorkflowTaskNode>()
                .eq(WorkflowTaskNode::getSourceModelCode, modelCode));
        if (nodeCount > 0) {
            return true;
        }
        long triggerCount = workflowTriggerRepository.count(new LambdaQueryWrapper<WorkflowTrigger>()
                .eq(WorkflowTrigger::getStartModelCode, modelCode));
        return triggerCount > 0;
    }

   /**
     * Excel导入；导入方式为空时默认更新覆盖（UPDATE_COVER），全量覆盖（FULL_COVER）
     * 会清理全局模型目录，须由前端显式选择并确认。
     *
     * @param multipartFile: 文件
     * @param importMode:    FULL_COVER / UPDATE_COVER，为空时默认 UPDATE_COVER
     * @return Integer
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @DistributedLock(
            name = "model-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).MODEL",
            expire = 600_000,
            acquireTimeout = 3_000,
            failureStrategy = ManagementLockFailureStrategy.class
    )
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public Integer importExcel(MultipartFile multipartFile, String importMode) throws IOException {
        if (StringUtils.isBlank(importMode)) {
            importMode = ImportModeEnum.UPDATE_COVER.getCode();
        }
        ArgumentAssert.isTrue(ImportModeEnum.FULL_COVER.getCode().equals(importMode) || ImportModeEnum.UPDATE_COVER.getCode().equals(importMode), "导入方式不正确");
        String originalFilename = multipartFile.getOriginalFilename();
        String extension = FileNameUtils.getExtension(originalFilename);
        ArgumentAssert.isTrue("json".equals(extension), "不是json文件,校验失败");
        String apiModelJson = IoUtil.read(multipartFile.getInputStream(), StandardCharsets.UTF_8);
        List<ApiModelExportVO> apiModelExportList = JSONArray.parseArray(apiModelJson, ApiModelExportVO.class);
        ImportedApiModelData importedData = buildImportedApiModelData(apiModelExportList, ImportModeEnum.UPDATE_COVER.getCode().equals(importMode));
        if (ImportModeEnum.FULL_COVER.getCode().equals(importMode)) {
            clearAllApiModelData();
        }
        if (ImportModeEnum.UPDATE_COVER.getCode().equals(importMode)) {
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
            ArgumentAssert.notEmpty(modelExportVo.getType(), "应用类型不能为空");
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
        // 全量覆盖清空全局模型目录：租户范围（model_scope/model_data_scope）与模型数据一并清理，
        // 避免残留悬空 scope 行（W-01：本地已出现指向不存在模型的孤儿 scope）
        modelScopeRepository.remove(new LambdaQueryWrapper<ModelScope>().isNotNull(ModelScope::getId));
        modelDataScopeRepository.remove(new LambdaQueryWrapper<ModelDataScope>().isNotNull(ModelDataScope::getId));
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
        JsonExportResponseWriter.writeJsonAttachment(response, "model_export_config", apiModelExportVoList);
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
