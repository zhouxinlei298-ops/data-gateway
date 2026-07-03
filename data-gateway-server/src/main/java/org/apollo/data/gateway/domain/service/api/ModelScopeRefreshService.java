package org.apollo.data.gateway.domain.service.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.application.service.api.ModelDataScopeRepository;
import org.apollo.data.gateway.application.service.api.ModelScopeRepository;
import org.apollo.data.gateway.domain.repository.api.ModelDataRepository;
import org.apollo.data.gateway.domain.repository.api.ModelRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRequestFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ApiResponseFieldRepository;
import org.apollo.data.gateway.domain.repository.system.TenantInfoRepository;
import org.apollo.data.gateway.infrastructure.entity.api.*;
import org.apollo.data.gateway.infrastructure.entity.system.TenantInfo;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 刷新模型与模型字段的租户使用范围。
 */
@Service
@RequiredArgsConstructor
public class ModelScopeRefreshService {

    private final ModelScopeRepository modelScopeRepository;
    private final ModelDataScopeRepository modelDataScopeRepository;
    private final ApiRepository apiRepository;
    private final ModelRepository modelRepository;
    private final ModelDataRepository modelDataRepository;
    private final ApiRequestFieldRepository apiRequestFieldRepository;
    private final ApiResponseFieldRepository apiResponseFieldRepository;
    private final TenantInfoRepository tenantInfoRepository;

    public void refreshModelScopeByApiId(Long apiId) {
        Api api = getScopedApi(apiId);
        if (api == null || StringUtils.isBlank(api.getModelCode())) {
            return;
        }
        Model model = modelRepository.getByCode(api.getAppType(), api.getModelCode());
        if (model == null) {
            return;
        }
        upsertModelScope(model.getId(), api.getTenantId(), resolveTenantName(api.getTenantId()));
    }

    public void pruneModelScope(String tenantId, String appType, String modelCode) {
        if (StringUtils.isAnyBlank(tenantId, modelCode)) {
            return;
        }
        Model model = modelRepository.getByCode(appType, modelCode);
        if (model == null || hasApiReference(tenantId, appType, modelCode)) {
            return;
        }
        modelScopeRepository.remove(new LambdaQueryWrapper<ModelScope>()
                .eq(ModelScope::getModelId, model.getId())
                .eq(ModelScope::getTenantId, tenantId));
    }

    public void refreshModelDataScopeByField(Long apiId, Long modelDataId) {
        Api api = getScopedApi(apiId);
        if (api == null || modelDataId == null) {
            return;
        }
        ModelData modelData = modelDataRepository.getById(modelDataId);
        if (modelData == null) {
            return;
        }
        Model model = modelRepository.getById(modelData.getModelId());
        if (model == null || !matchesApiModel(api, model)) {
            return;
        }
        refreshModelScopeByApiId(apiId);
        upsertModelDataScope(modelData.getId(), modelData.getModelId(), api.getTenantId(), resolveTenantName(api.getTenantId()));
    }

    public void pruneModelDataScope(Long apiId, Long modelDataId) {
        Api api = getScopedApi(apiId);
        if (api == null || modelDataId == null || hasFieldReference(api.getTenantId(), modelDataId)) {
            return;
        }
        modelDataScopeRepository.remove(new LambdaQueryWrapper<ModelDataScope>()
                .eq(ModelDataScope::getModelDataId, modelDataId)
                .eq(ModelDataScope::getTenantId, api.getTenantId()));
    }

    private Api getScopedApi(Long apiId) {
        if (apiId == null) {
            return null;
        }
        Api api = apiRepository.getById(apiId);
        if (api == null || StringUtils.isBlank(api.getTenantId())) {
            return null;
        }
        return api;
    }

    private void upsertModelScope(Long modelId, String tenantId, String tenantName) {
        ModelScope scope = modelScopeRepository.getOne(new LambdaQueryWrapper<ModelScope>()
                .eq(ModelScope::getModelId, modelId)
                .eq(ModelScope::getTenantId, tenantId)
                .last("limit 1"));
        if (scope == null) {
            modelScopeRepository.save(new ModelScope()
                    .setModelId(modelId)
                    .setTenantId(tenantId)
                    .setTenantName(tenantName)
                    .setUpdatedBy(currentActor())
                    .setUpdatedAt(LocalDateTime.now()));
            return;
        }
        scope.setTenantName(tenantName)
                .setUpdatedBy(currentActor())
                .setUpdatedAt(LocalDateTime.now());
        modelScopeRepository.updateById(scope);
    }

    private void upsertModelDataScope(Long modelDataId, Long modelId, String tenantId, String tenantName) {
        ModelDataScope scope = modelDataScopeRepository.getOne(new LambdaQueryWrapper<ModelDataScope>()
                .eq(ModelDataScope::getModelDataId, modelDataId)
                .eq(ModelDataScope::getTenantId, tenantId)
                .last("limit 1"));
        if (scope == null) {
            modelDataScopeRepository.save(new ModelDataScope()
                    .setModelDataId(modelDataId)
                    .setModelId(modelId)
                    .setTenantId(tenantId)
                    .setTenantName(tenantName)
                    .setUpdatedBy(currentActor())
                    .setUpdatedAt(LocalDateTime.now()));
            return;
        }
        scope.setModelId(modelId)
                .setTenantName(tenantName)
                .setUpdatedBy(currentActor())
                .setUpdatedAt(LocalDateTime.now());
        modelDataScopeRepository.updateById(scope);
    }

    private boolean hasApiReference(String tenantId, String appType, String modelCode) {
        return apiRepository.count(new LambdaQueryWrapper<Api>()
                .eq(Api::getTenantId, tenantId)
                .eq(Api::getModelCode, modelCode)
                .eq(StringUtils.isNotBlank(appType), Api::getAppType, appType)) > 0;
    }

    private boolean hasFieldReference(String tenantId, Long modelDataId) {
        return hasRequestFieldReference(tenantId, modelDataId) || hasResponseFieldReference(tenantId, modelDataId);
    }

    private boolean hasRequestFieldReference(String tenantId, Long modelDataId) {
        List<ApiRequestField> fields = apiRequestFieldRepository.list(new LambdaQueryWrapper<ApiRequestField>()
                .select(ApiRequestField::getApiId)
                .eq(ApiRequestField::getModelDataId, modelDataId));
        return hasApiInTenant(fields.stream()
                .map(ApiRequestField::getApiId)
                .filter(Objects::nonNull)
                .toList(), tenantId);
    }

    private boolean hasResponseFieldReference(String tenantId, Long modelDataId) {
        List<ApiResponseField> fields = apiResponseFieldRepository.list(new LambdaQueryWrapper<ApiResponseField>()
                .select(ApiResponseField::getApiId)
                .eq(ApiResponseField::getModelDataId, modelDataId));
        return hasApiInTenant(fields.stream()
                .map(ApiResponseField::getApiId)
                .filter(Objects::nonNull)
                .toList(), tenantId);
    }

    private boolean hasApiInTenant(List<Long> apiIds, String tenantId) {
        if (CollectionUtils.isEmpty(apiIds)) {
            return false;
        }
        return apiRepository.count(new LambdaQueryWrapper<Api>()
                .in(Api::getId, apiIds)
                .eq(Api::getTenantId, tenantId)) > 0;
    }

    private boolean matchesApiModel(Api api, Model model) {
        return StringUtils.equals(model.getCode(), api.getModelCode())
                && (StringUtils.isBlank(api.getAppType()) || StringUtils.equals(model.getType(), api.getAppType()));
    }

    private String resolveTenantName(String tenantId) {
        TenantInfo tenantInfo = tenantInfoRepository.getByTenantId(tenantId);
        if (tenantInfo == null) {
            return tenantId;
        }
        return StringUtils.defaultIfBlank(tenantInfo.getName(), tenantId);
    }

    private String currentActor() {
        try {
            return StringUtils.defaultIfBlank(RequestLocalContextHolder.getName(), "system");
        } catch (Exception ex) {
            return "system";
        }
    }
}
