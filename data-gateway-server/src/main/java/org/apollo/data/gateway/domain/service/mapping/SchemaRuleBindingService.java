package org.apollo.data.gateway.domain.service.mapping;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.sparkzxl.core.support.ArgumentException;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import org.apollo.data.gateway.domain.model.vo.api.ApiVO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskVO;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.application.EnvironmentVariableRepository;
import org.apollo.data.gateway.domain.repository.mapping.SchemaRuleTemplateRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.application.EnvironmentVariable;
import org.apollo.data.gateway.infrastructure.entity.mapping.SchemaRuleTemplate;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestSchemaDefinition;
import org.apollo.data.gateway.infrastructure.framework.entity.ResponseSchemaDefinition;
import org.apollo.data.gateway.infrastructure.framework.enums.ApiRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.RequestSchemaDatasourceEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleKindEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.skeleton.SchemaRuleValidator;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 资源与任务的结构规则绑定：只能引用模板，保存时按模板定义物化并记录来源。
 *
 * <p>不接收手写的规则 JSON：页面保存以模板编码为准，导入文件里的规则必须与启用模板的定义等值。</p>
 *
 * @author zhouxinlei
 * @since 2026-12-30
 */
@Service
@RequiredArgsConstructor
public class SchemaRuleBindingService {

    /** 库表形态资源形式：按 ADR-0007 免填全部结构规则。 */
    private static final String DATABASE_FORM = "database";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final SchemaRuleTemplateRepository templates;
    private final EnvironmentVariableRepository variables;
    private final ApiRepository apiRepository;
    private final SchemaRuleValidator validator;

    /**
     * 资源保存与更新：按必填矩阵校验并物化三个结构规则。
     *
     * @param api         待落库的资源，规则列与来源列由本方法写入
     * @param existing    库中原记录，新增时为 null
     * @param requestCode 请求结构模板编码
     * @param resultCode  响应模型模板编码
     * @param responseCode 响应结构模板编码
     */
    public void bindApi(Api api, Api existing, String requestCode, String resultCode, String responseCode) {
        boolean source = ApiRoleEnum.SOURCE.getCode().equals(api.getApiRole());
        boolean databaseForm = DATABASE_FORM.equals(api.getRpcType());
        Map<String, SchemaRuleTemplate> byCode = loadByCode();
        Map<Long, SchemaRuleTemplate> byId = byCode.values().stream()
                .collect(Collectors.toMap(SchemaRuleTemplate::getId, Function.identity()));
        if (source) {
            api.setResponseResultSchema(null);
            api.setResponseResultSchemaTemplateId(null);
            api.setResponseDataSchema(null);
            api.setResponseDataSchemaTemplateId(null);
            resultCode = null;
            responseCode = null;
        }
        boolean requestRequired = !databaseForm;
        boolean resultRequired = !source && !databaseForm;
        var request = resolve(existing == null ? null : existing.getRequestDataSchemaTemplateId(),
                existing == null ? null : existing.getRequestDataSchema(), requestCode,
                SchemaRuleKindEnum.REQUEST_DATA, api.getApiRole(), api.getRpcType(), requestRequired, byCode, byId);
        api.setRequestDataSchema(request.definition());
        api.setRequestDataSchemaTemplateId(request.templateId());
        var result = resolve(existing == null ? null : existing.getResponseResultSchemaTemplateId(),
                existing == null ? null : existing.getResponseResultSchema(), resultCode,
                SchemaRuleKindEnum.RESPONSE_RESULT, api.getApiRole(), api.getRpcType(), resultRequired, byCode, byId);
        api.setResponseResultSchema(result.definition());
        api.setResponseResultSchemaTemplateId(result.templateId());
        var response = resolve(existing == null ? null : existing.getResponseDataSchemaTemplateId(),
                existing == null ? null : existing.getResponseDataSchema(), responseCode,
                SchemaRuleKindEnum.RESPONSE_DATA, api.getApiRole(), api.getRpcType(), false, byCode, byId);
        api.setResponseDataSchema(response.definition());
        api.setResponseDataSchemaTemplateId(response.templateId());
    }

    /**
     * 资源导入：规则 JSON 必须与某个启用模板的定义等值。
     *
     * @param api 待落库的资源，规则列与来源列由本方法写入
     * @param ownerLabel 导入行标识，用于定位校验失败的行
     */
    public void importApi(Api api, String ownerLabel) {
        boolean source = ApiRoleEnum.SOURCE.getCode().equals(api.getApiRole());
        Map<SchemaRuleKindEnum, List<SchemaRuleTemplate>> enabled = loadEnabledByKind();
        api.setRequestDataSchemaTemplateId(matchEnabled(enabled, SchemaRuleKindEnum.REQUEST_DATA,
                api.getRequestDataSchema(), ownerLabel));
        if (source) {
            api.setResponseResultSchema(null);
            api.setResponseResultSchemaTemplateId(null);
            api.setResponseDataSchema(null);
            api.setResponseDataSchemaTemplateId(null);
            return;
        }
        api.setResponseResultSchemaTemplateId(matchEnabled(enabled, SchemaRuleKindEnum.RESPONSE_RESULT,
                api.getResponseResultSchema(), ownerLabel));
        api.setResponseDataSchemaTemplateId(matchEnabled(enabled, SchemaRuleKindEnum.RESPONSE_DATA,
                api.getResponseDataSchema(), ownerLabel));
    }

    /**
     * 任务保存与更新：物化目标入参规则并校验目标应用的环境变量。
     *
     * @param task         待落库的任务，规则列与来源列由本方法写入
     * @param existing     库中原记录，新增时为 null
     * @param templateCode 目标入参规则模板编码
     */
    public void bindTask(TransformTask task, TransformTask existing, String templateCode) {
        Map<String, SchemaRuleTemplate> byCode = loadByCode();
        Map<Long, SchemaRuleTemplate> byId = byCode.values().stream()
                .collect(Collectors.toMap(SchemaRuleTemplate::getId, Function.identity()));
        boolean required = !DATABASE_FORM.equals(rpcTypeOf(task));
        var binding = resolve(existing == null ? null : existing.getTargetParamRuleTemplateId(),
                existing == null ? null : existing.getTargetParamRuleSchema(), templateCode,
                SchemaRuleKindEnum.TARGET_PARAM_RULE, null, null, required, byCode, byId);
        task.setTargetParamRuleSchema(binding.definition());
        task.setTargetParamRuleTemplateId(binding.templateId());
        if (binding.rematerialized()) {
            assertEnvironmentVariables(task, binding.definition());
        }
    }

    /**
     * 任务导入：规则 JSON 必须与某个启用模板的定义等值，并校验环境变量。
     *
     * @param task 待落库的任务
     * @param ownerLabel 导入行标识，用于定位校验失败的行
     */
    public void importTask(TransformTask task, String ownerLabel) {
        Long templateId = matchEnabled(loadEnabledByKind(), SchemaRuleKindEnum.TARGET_PARAM_RULE,
                task.getTargetParamRuleSchema(), ownerLabel);
        task.setTargetParamRuleTemplateId(templateId);
        if (task.getTargetParamRuleSchema() != null && !task.getTargetParamRuleSchema().isBlank()) {
            assertEnvironmentVariables(task, task.getTargetParamRuleSchema());
        }
    }

    /**
     * 列表与详情回填模板编码，行与视图按下标一一对应。
     *
     * @param rows  实体列表
     * @param views 与实体同序的视图列表
     */
    public void populateApiCodes(List<Api> rows, List<ApiVO> views) {
        if (rows.isEmpty()) {
            return;
        }
        ArgumentAssert.isTrue(rows.size() == views.size(), "资源与视图数量不一致");
        Map<Long, String> codeById = loadCodeById(rows.stream()
                .flatMap(api -> Arrays.<Long>stream(new Long[] {api.getRequestDataSchemaTemplateId(),
                        api.getResponseResultSchemaTemplateId(), api.getResponseDataSchemaTemplateId()}))
                .filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new)));
        for (int i = 0; i < rows.size(); i++) {
            Api api = rows.get(i);
            if (api == null) {
                continue;
            }
            ApiVO view = views.get(i);
            view.setRequestDataSchemaTemplateCode(codeById.get(api.getRequestDataSchemaTemplateId()));
            view.setResponseResultSchemaTemplateCode(codeById.get(api.getResponseResultSchemaTemplateId()));
            view.setResponseDataSchemaTemplateCode(codeById.get(api.getResponseDataSchemaTemplateId()));
        }
    }

    /**
     * 列表与详情回填任务的目标入参规则模板编码。
     *
     * @param rows  实体列表
     * @param views 与实体同序的视图列表
     */
    public void populateTaskCodes(List<TransformTask> rows, List<TransformTaskVO> views) {
        if (rows.isEmpty()) {
            return;
        }
        ArgumentAssert.isTrue(rows.size() == views.size(), "任务与视图数量不一致");
        Map<Long, String> codeById = loadCodeById(rows.stream()
                .map(TransformTask::getTargetParamRuleTemplateId)
                .filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new)));
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i) == null) {
                continue;
            }
            views.get(i).setTargetParamRuleTemplateCode(codeById.get(rows.get(i).getTargetParamRuleTemplateId()));
        }
    }

    /**
     * @param templateCode 模板编码
     * @return 模板主键，未命中返回 -1
     */
    public Long lookupId(String templateCode) {
        if (templateCode == null || templateCode.isBlank()) {
            return -1L;
        }
        SchemaRuleTemplate template = templates.getOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SchemaRuleTemplate>()
                .eq(SchemaRuleTemplate::getTemplateCode, templateCode).last("LIMIT 1"));
        return template == null ? -1L : template.getId();
    }

    /**
     * 切换引用前校验目标模板对该资源适用。
     *
     * @param template 目标模板
     * @param api      引用方资源
     */
    public void validateSwitch(SchemaRuleTemplate template, Api api) {
        checkApplicable(template, api.getApiRole(), api.getRpcType());
    }

    /**
     * 切换引用前校验目标模板对该任务适用。
     *
     * @param template 目标模板
     * @param task     引用方任务
     */
    public void validateSwitch(SchemaRuleTemplate template, TransformTask task) {
        assertEnvironmentVariables(task, template.getDefinition());
    }

    private Binding resolve(Long existingId, String existingDefinition, String code, SchemaRuleKindEnum kind,
            String role, String rpcType, boolean required, Map<String, SchemaRuleTemplate> byCode,
            Map<Long, SchemaRuleTemplate> byId) {
        if (code == null || code.isBlank()) {
            ArgumentAssert.isTrue(!required, "请选择" + label(kind));
            return new Binding(null, null, false);
        }
        SchemaRuleTemplate existing = existingId == null ? null : byId.get(existingId);
        if (existing != null && code.equals(existing.getTemplateCode())) {
            return new Binding(existingDefinition, existingId, false);
        }
        SchemaRuleTemplate template = byCode.get(code);
        ArgumentAssert.notNull(template, "结构规则模板不存在：" + code);
        ArgumentAssert.isTrue(Boolean.TRUE.equals(template.getStatus()),
                "结构规则模板已停用：" + template.getTemplateName());
        ArgumentAssert.isTrue(kind.name().equals(template.getSchemaKind()),
                "模板与" + label(kind) + "不匹配：" + template.getTemplateName());
        checkApplicable(template, role, rpcType);
        validator.validate(kind, template.getDefinition());
        return new Binding(template.getDefinition(), template.getId(), true);
    }

    private void checkApplicable(SchemaRuleTemplate template, String role, String rpcType) {
        if (role != null && template.getApplicableRoles() != null && !template.getApplicableRoles().isBlank()) {
            Set<String> roles = split(template.getApplicableRoles());
            ArgumentAssert.isTrue(roles.contains(role),
                    "模板不适用于当前资源角色：" + template.getTemplateName());
        }
        if (rpcType != null && template.getApplicableRpcTypes() != null
                && !template.getApplicableRpcTypes().isBlank()) {
            Set<String> types = split(template.getApplicableRpcTypes());
            ArgumentAssert.isTrue(types.contains(rpcType),
                    "模板不适用于当前资源形式：" + template.getTemplateName());
        }
    }

    private Long matchEnabled(Map<SchemaRuleKindEnum, List<SchemaRuleTemplate>> enabled,
            SchemaRuleKindEnum kind, String definition, String ownerLabel) {
        if (definition == null || definition.isBlank()) {
            return null;
        }
        for (SchemaRuleTemplate template : enabled.getOrDefault(kind, List.of())) {
            if (equivalent(kind, definition, template.getDefinition())) {
                return template.getId();
            }
        }
        throw new ArgumentException(Objects.requireNonNullElse(ownerLabel, "")
                + "请先在结构规则模板中建立" + label(kind));
    }

    private boolean equivalent(SchemaRuleKindEnum kind, String left, String right) {
        try {
            if (kind == SchemaRuleKindEnum.RESPONSE_RESULT || kind == SchemaRuleKindEnum.RESPONSE_DATA) {
                return MAPPER.readValue(left, ResponseSchemaDefinition.class)
                        .equals(MAPPER.readValue(right, ResponseSchemaDefinition.class));
            }
            return MAPPER.readValue(left, RequestSchemaDefinition.class)
                    .equals(MAPPER.readValue(right, RequestSchemaDefinition.class));
        } catch (JsonProcessingException ex) {
            throw new ArgumentException("结构规则格式不正确，请检查是否为合法的 JSON 对象");
        }
    }

    private void assertEnvironmentVariables(TransformTask task, String definition) {
        Set<String> existing = variables.listByAppId(task.getTargetAppId()).stream()
                .filter(variable -> Boolean.TRUE.equals(variable.getStatus()))
                .map(EnvironmentVariable::getVariableKey)
                .collect(Collectors.toSet());
        assertEnvironmentVariableKeys(task, definition, existing);
    }

    /**
     * 按给定的可用键校验定义引用的环境变量，用于跨租户切换引用。
     *
     * @param task       引用方任务
     * @param definition 目标入参规则定义
     * @param available  目标应用启用的环境变量键
     */
    public void assertEnvironmentVariableKeys(TransformTask task, String definition, Set<String> available) {
        Set<String> keys = environmentVariableKeys(definition);
        if (keys.isEmpty()) {
            return;
        }
        List<String> missing = keys.stream().filter(key -> !available.contains(key)).sorted().toList();
        ArgumentAssert.isTrue(missing.isEmpty(),
                "目标应用缺少环境变量：" + String.join("、", missing));
    }

    /**
     * 取出定义中来源为环境变量的叶子字段名。
     *
     * @param definition 目标入参规则定义
     * @return 环境变量键
     */
    public Set<String> environmentVariableKeys(String definition) {
        RequestSchemaDefinition root;
        try {
            root = MAPPER.readValue(definition, RequestSchemaDefinition.class);
        } catch (JsonProcessingException ex) {
            throw new ArgumentException("结构规则格式不正确，请检查是否为合法的 JSON 对象");
        }
        Set<String> keys = new LinkedHashSet<>();
        collectEnvironmentVariableKeys(null, root, keys);
        return keys;
    }

    private void collectEnvironmentVariableKeys(String name, RequestSchemaDefinition node, Set<String> keys) {
        if (node == null) {
            return;
        }
        if (name != null && RequestSchemaDatasourceEnum.ENVIRONMENT_VARIABLE.getCode().equals(node.getDatasource())) {
            keys.add(name);
        }
        if (node.getProperties() == null) {
            return;
        }
        node.getProperties().forEach((childName, child) -> collectEnvironmentVariableKeys(childName, child, keys));
    }

    private String rpcTypeOf(TransformTask task) {
        if (task.getTargetApiId() == null) {
            return null;
        }
        Api targetApi = apiRepository.getById(task.getTargetApiId());
        return targetApi == null ? null : targetApi.getRpcType();
    }

    private Map<String, SchemaRuleTemplate> loadByCode() {
        return templates.list().stream()
                .collect(Collectors.toMap(SchemaRuleTemplate::getTemplateCode, Function.identity(),
                        (left, right) -> left, LinkedHashMap::new));
    }

    private Map<SchemaRuleKindEnum, List<SchemaRuleTemplate>> loadEnabledByKind() {
        return templates.list().stream()
                .filter(template -> Boolean.TRUE.equals(template.getStatus()))
                // 等值匹配的先后顺序：内置模板优先，其次排序值，最后主键，保证来源列指向可预期。
                .sorted(Comparator.comparing((SchemaRuleTemplate template) -> Boolean.TRUE.equals(template.getBuiltin()) ? 0 : 1)
                        .thenComparing(template -> template.getSort() == null ? Integer.MAX_VALUE : template.getSort())
                        .thenComparing(SchemaRuleTemplate::getId))
                .collect(Collectors.groupingBy(
                        template -> SchemaRuleKindEnum.valueOf(template.getSchemaKind()),
                        LinkedHashMap::new, Collectors.toList()));
    }

    private Map<Long, String> loadCodeById(Set<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return templates.listByIds(ids).stream()
                .collect(Collectors.toMap(SchemaRuleTemplate::getId, SchemaRuleTemplate::getTemplateCode));
    }

    private Set<String> split(String value) {
        return Arrays.stream(value.split(",")).map(String::trim).filter(item -> !item.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private String label(SchemaRuleKindEnum kind) {
        return switch (kind) {
            case REQUEST_DATA -> "请求结构解析";
            case RESPONSE_RESULT -> "响应模型解析";
            case RESPONSE_DATA -> "响应结构解析";
            case TARGET_PARAM_RULE -> "目标入参规则";
        };
    }

    /**
     * @param definition     写入规则列的定义
     * @param templateId     写入来源列的模板主键
     * @param rematerialized 是否本次按模板重新物化
     */
    private record Binding(String definition, Long templateId, boolean rematerialized) {
    }
}
