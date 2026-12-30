package org.apollo.data.gateway.domain.service.mapping;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.support.ArgumentException;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.lock.annotation.DistributedLock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.mapping.SchemaRuleTemplateService;
import org.apollo.data.gateway.domain.convert.SchemaRuleTemplateConvert;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleSwitchDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleTemplateDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleTemplatePreviewDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleTemplateSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleTemplateUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.SchemaRulePreviewVO;
import org.apollo.data.gateway.domain.model.vo.mapping.SchemaRuleReferenceVO;
import org.apollo.data.gateway.domain.model.vo.mapping.SchemaRuleReferencesVO;
import org.apollo.data.gateway.domain.model.vo.mapping.SchemaRuleSwitchPreviewVO;
import org.apollo.data.gateway.domain.model.vo.mapping.SchemaRuleTemplateVO;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.mapping.SchemaRuleTemplateRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.mapping.SchemaRuleTemplate;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.enums.ApiRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleKindEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleSkeletonTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockFailureStrategy;
import org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys;
import org.apollo.data.gateway.infrastructure.framework.resolver.skeleton.SchemaRuleRenderer;
import org.apollo.data.gateway.infrastructure.framework.resolver.skeleton.SchemaRuleSkeletonPluginRegistry;
import org.apollo.data.gateway.infrastructure.framework.resolver.skeleton.SchemaRuleSkeletonVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 结构规则模板管理服务实现。
 *
 * <p>内置模板不可修改、不可停用；被依赖的自定义模板不可改定义、不可停用，
 * 变更只能走「复制为新模板、切换引用、停用旧模板」。</p>
 *
 * @author zhouxinlei
 * @since 2026-12-30
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SchemaRuleTemplateServiceImpl implements SchemaRuleTemplateService {

    private static final Pattern TEMPLATE_CODE_PATTERN =
            Pattern.compile("^[A-Z][A-Z0-9_]*(\\.[A-Z][A-Z0-9_]*){2}$");

    private static final Map<SchemaRuleKindEnum, String> API_COLUMNS = Map.of(
            SchemaRuleKindEnum.REQUEST_DATA, "request_data_schema",
            SchemaRuleKindEnum.RESPONSE_RESULT, "response_result_schema",
            SchemaRuleKindEnum.RESPONSE_DATA, "response_data_schema");

    private final SchemaRuleTemplateRepository schemaRuleTemplateRepository;
    private final SchemaRuleRenderer schemaRuleRenderer;
    private final SchemaRuleSkeletonPluginRegistry schemaRuleSkeletonPluginRegistry;
    private final SchemaRuleBindingService schemaRuleBindingService;
    private final ApiRepository apiRepository;

    @Override
    public Page<SchemaRuleTemplateVO> page(Page<SchemaRuleTemplate> page, SchemaRuleTemplateDTO query) {
        LambdaQueryWrapper<SchemaRuleTemplate> wrapper = buildQuery(query);
        Page<SchemaRuleTemplate> result = schemaRuleTemplateRepository.page(page, wrapper);
        Page<SchemaRuleTemplateVO> voPage = SchemaRuleTemplateConvert.INSTANCE
                .convertSchemaRuleTemplateVoPage(result);
        fillReferenceCount(voPage.getRecords());
        return voPage;
    }

    @Override
    public List<SchemaRuleTemplateVO> list(SchemaRuleTemplateDTO query) {
        List<SchemaRuleTemplate> templates = schemaRuleTemplateRepository.list(buildQuery(query));
        List<SchemaRuleTemplateVO> views = SchemaRuleTemplateConvert.INSTANCE
                .convertSchemaRuleTemplateVoList(templates);
        fillReferenceCount(views);
        return views;
    }

    @Override
    public SchemaRuleTemplateVO getById(Long id) {
        ArgumentAssert.notNull(id, "模板ID不能为空");
        SchemaRuleTemplate template = schemaRuleTemplateRepository.getById(id);
        ArgumentAssert.notNull(template, "结构规则模板不存在");
        SchemaRuleTemplateVO view = SchemaRuleTemplateConvert.INSTANCE.convertSchemaRuleTemplateVo(template);
        view.setReferenceCount(schemaRuleTemplateRepository.countReferences(id));
        return view;
    }

    @Override
    public SchemaRuleTemplateVO getByTemplateCode(String templateCode) {
        ArgumentAssert.notEmpty(templateCode, "模板编码不能为空");
        SchemaRuleTemplate template = requireByCode(templateCode);
        SchemaRuleTemplateVO view = SchemaRuleTemplateConvert.INSTANCE.convertSchemaRuleTemplateVo(template);
        view.setReferenceCount(schemaRuleTemplateRepository.countReferences(template.getId()));
        return view;
    }

    @Override
    public List<SchemaRuleSkeletonVO> listSkeletons() {
        return schemaRuleSkeletonPluginRegistry.list();
    }

    @Override
    public SchemaRulePreviewVO preview(SchemaRuleTemplatePreviewDTO dto) {
        ArgumentAssert.notNull(dto, "预览参数不能为空");
        if (Boolean.TRUE.equals(dto.getCheckOnly())) {
            try {
                assertCodeAvailable(dto.getTemplateCode(), dto.getId());
                assertNameAvailable(dto.getTemplateName(), dto.getId());
                return new SchemaRulePreviewVO(null, null, null, true, null);
            } catch (ArgumentException ex) {
                return new SchemaRulePreviewVO(null, null, null, false, ex.getMessage());
            }
        }
        try {
            var rendered = schemaRuleRenderer.render(kindOf(dto.getSchemaKind()), typeOf(dto.getSkeletonType()),
                    dto.getSkeletonConfig());
            return new SchemaRulePreviewVO(rendered.definition(), rendered.definitionHash(), rendered.summary(),
                    true, null);
        } catch (ArgumentException | IllegalArgumentException ex) {
            return new SchemaRulePreviewVO(null, null, null, false, ex.getMessage());
        }
    }

    @Override
    @DistributedLock(name = "schema-rule-template-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).SCHEMA_RULE_TEMPLATE",
            expire = 30_000, acquireTimeout = 3_000, failureStrategy = ManagementLockFailureStrategy.class)
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300,
            rollbackFor = Exception.class)
    public boolean save(SchemaRuleTemplateSaveDTO dto) {
        ArgumentAssert.notNull(dto, "模板不能为空");
        assertCodeFormat(dto.getTemplateCode());
        assertCodeAvailable(dto.getTemplateCode(), null);
        assertNameAvailable(dto.getTemplateName(), null);
        var rendered = schemaRuleRenderer.render(kindOf(dto.getSchemaKind()), typeOf(dto.getSkeletonType()),
                dto.getSkeletonConfig());
        SchemaRuleTemplate entity = SchemaRuleTemplateConvert.INSTANCE.convertSchemaRuleTemplate(dto);
        entity.setId(null);
        entity.setDefinition(rendered.definition());
        entity.setDefinitionHash(rendered.definitionHash());
        entity.setBuiltin(Boolean.FALSE);
        entity.setVersion(1);
        entity.setStatus(dto.getStatus() == null || dto.getStatus());
        entity.setSort(dto.getSort() == null ? 0 : dto.getSort());
        return schemaRuleTemplateRepository.save(entity);
    }

    @Override
    @DistributedLock(name = "schema-rule-template-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).SCHEMA_RULE_TEMPLATE",
            expire = 30_000, acquireTimeout = 3_000, failureStrategy = ManagementLockFailureStrategy.class)
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300,
            rollbackFor = Exception.class)
    public boolean updateById(SchemaRuleTemplateUpdateDTO dto) {
        ArgumentAssert.notNull(dto, "模板不能为空");
        ArgumentAssert.notNull(dto.getId(), "模板ID不能为空");
        SchemaRuleTemplate original = schemaRuleTemplateRepository.getById(dto.getId());
        ArgumentAssert.notNull(original, "结构规则模板不存在");
        ArgumentAssert.isTrue(!Boolean.TRUE.equals(original.getBuiltin()), "内置模板不可修改");
        ArgumentAssert.isTrue(Objects.equals(original.getTemplateCode(), dto.getTemplateCode()), "模板编码创建后不可修改");
        assertNameAvailable(dto.getTemplateName(), dto.getId());
        long references = schemaRuleTemplateRepository.countReferences(original.getId());
        if (references > 0) {
            // 被依赖的模板只允许改名称、规约方、排序与备注；适用范围与状态一并锁定，防止绕过界面直调接口停用。
            String dependency = buildDependencyMessage(original, references);
            ArgumentAssert.isTrue(dto.getApplicableRoles() == null
                    || Objects.equals(original.getApplicableRoles(), dto.getApplicableRoles()), dependency);
            ArgumentAssert.isTrue(dto.getApplicableRpcTypes() == null
                    || Objects.equals(original.getApplicableRpcTypes(), dto.getApplicableRpcTypes()), dependency);
            ArgumentAssert.isTrue(dto.getStatus() == null
                    || Objects.equals(original.getStatus(), dto.getStatus()), dependency);
        }
        boolean definitionChanged = !Objects.equals(original.getSchemaKind(), dto.getSchemaKind())
                || !Objects.equals(original.getSkeletonType(), dto.getSkeletonType())
                || !Objects.equals(original.getSkeletonConfig(), dto.getSkeletonConfig());
        SchemaRuleTemplate entity = SchemaRuleTemplateConvert.INSTANCE.convertSchemaRuleTemplate(dto);
        entity.setBuiltin(Boolean.FALSE);
        entity.setVersion((original.getVersion() == null ? 1 : original.getVersion()) + 1);
        if (definitionChanged) {
            ArgumentAssert.isTrue(references == 0, buildDependencyMessage(original, references));
            var rendered = schemaRuleRenderer.render(kindOf(dto.getSchemaKind()), typeOf(dto.getSkeletonType()),
                    dto.getSkeletonConfig());
            entity.setDefinition(rendered.definition());
            entity.setDefinitionHash(rendered.definitionHash());
        } else {
            entity.setDefinition(original.getDefinition());
            entity.setDefinitionHash(original.getDefinitionHash());
        }
        return schemaRuleTemplateRepository.updateById(entity);
    }

    @Override
    @DistributedLock(name = "schema-rule-template-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).SCHEMA_RULE_TEMPLATE",
            expire = 30_000, acquireTimeout = 3_000, failureStrategy = ManagementLockFailureStrategy.class)
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300,
            rollbackFor = Exception.class)
    public boolean updateStatus(Long id, Boolean status) {
        ArgumentAssert.notNull(id, "模板ID不能为空");
        ArgumentAssert.notNull(status, "模板状态不能为空");
        SchemaRuleTemplate template = schemaRuleTemplateRepository.getById(id);
        ArgumentAssert.notNull(template, "结构规则模板不存在");
        ArgumentAssert.isTrue(!Boolean.TRUE.equals(template.getBuiltin()), "内置模板不可停用");
        if (!status) {
            long references = schemaRuleTemplateRepository.countReferences(id);
            ArgumentAssert.isTrue(references == 0, buildDependencyMessage(template, references));
        }
        return schemaRuleTemplateRepository.updateById(new SchemaRuleTemplate().setId(id).setStatus(status));
    }

    @Override
    public SchemaRuleReferencesVO references(String templateCode) {
        SchemaRuleTemplate template = requireByCode(templateCode);
        return buildReferences(template.getId());
    }

    @Override
    public SchemaRuleSwitchPreviewVO switchPreview(SchemaRuleSwitchDTO dto) {
        SchemaRuleTemplate source = requireByCode(dto.getSourceTemplateCode());
        SchemaRuleTemplate target = requireSwitchTarget(source, dto.getTargetTemplateCode());
        return new SchemaRuleSwitchPreviewVO(buildReferences(source.getId()),
                Objects.equals(source.getDefinitionHash(), target.getDefinitionHash()),
                summaryOf(source), summaryOf(target));
    }

    @Override
    @DistributedLock(name = "schema-rule-template-write",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).SCHEMA_RULE_TEMPLATE",
            expire = 30_000, acquireTimeout = 3_000, failureStrategy = ManagementLockFailureStrategy.class)
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300,
            rollbackFor = Exception.class)
    public boolean switchReferences(SchemaRuleSwitchDTO dto) {
        ArgumentAssert.notNull(dto, "切换参数不能为空");
        String first = dto.getSourceTemplateCode().compareTo(dto.getTargetTemplateCode()) < 0
                ? dto.getSourceTemplateCode() : dto.getTargetTemplateCode();
        String second = first.equals(dto.getSourceTemplateCode()) ? dto.getTargetTemplateCode()
                : dto.getSourceTemplateCode();
        schemaRuleTemplateRepository.lockByCode(first);
        schemaRuleTemplateRepository.lockByCode(second);
        SchemaRuleTemplate source = requireByCode(dto.getSourceTemplateCode());
        SchemaRuleTemplate target = requireSwitchTarget(source, dto.getTargetTemplateCode());
        List<Map<String, Object>> apis = schemaRuleTemplateRepository.listApiReferences(source.getId());
        List<Map<String, Object>> tasks = schemaRuleTemplateRepository.listTaskReferences(source.getId());
        for (Map<String, Object> reference : apis) {
            schemaRuleBindingService.validateSwitch(target, new Api()
                    .setApiRole((String) reference.get("group"))
                    .setRpcType((String) reference.get("rpcType")));
        }
        for (Map<String, Object> reference : tasks) {
            Set<String> available = new HashSet<>(schemaRuleTemplateRepository.listEnabledVariableKeys(
                    (String) reference.get("tenantId"), (String) reference.get("targetAppId")));
            schemaRuleBindingService.assertEnvironmentVariableKeys(new TransformTask()
                    .setTargetAppId((String) reference.get("targetAppId")), target.getDefinition(), available);
        }
        SchemaRuleKindEnum kind = SchemaRuleKindEnum.valueOf(source.getSchemaKind());
        if (kind == SchemaRuleKindEnum.TARGET_PARAM_RULE) {
            schemaRuleTemplateRepository.switchTaskReferences(source.getId(), target.getId(),
                    target.getDefinition());
        } else {
            schemaRuleTemplateRepository.switchApiColumn(API_COLUMNS.get(kind), source.getId(), target.getId(),
                    target.getDefinition());
        }
        registerApiCacheInvalidation(apis);
        return true;
    }

    private void registerApiCacheInvalidation(List<Map<String, Object>> apis) {
        if (apis.isEmpty()) {
            return;
        }
        List<Long> apiIds = new ArrayList<>();
        for (Map<String, Object> reference : apis) {
            apiIds.add(Long.parseLong(String.valueOf(reference.get("id"))));
        }
        Runnable invalidation = () -> apiIds.forEach(apiId -> {
            try {
                apiRepository.clearApiDataCache(apiId);
            } catch (Exception ex) {
                log.error("切换引用后清理资源缓存失败：apiId={}", apiId, ex);
            }
        });
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    invalidation.run();
                }
            });
        } else {
            invalidation.run();
        }
    }

    private SchemaRuleReferencesVO buildReferences(Long templateId) {
        List<SchemaRuleReferenceVO> sources = new ArrayList<>();
        List<SchemaRuleReferenceVO> targets = new ArrayList<>();
        List<SchemaRuleReferenceVO> tasks = new ArrayList<>();
        for (Map<String, Object> reference : schemaRuleTemplateRepository.listApiReferences(templateId)) {
            SchemaRuleReferenceVO view = toReference(reference);
            if (ApiRoleEnum.SOURCE.getCode().equals(view.group())) {
                sources.add(view);
            } else {
                targets.add(view);
            }
        }
        for (Map<String, Object> reference : schemaRuleTemplateRepository.listTaskReferences(templateId)) {
            tasks.add(toReference(reference));
        }
        return new SchemaRuleReferencesVO(sources, targets, tasks,
                (long) sources.size() + targets.size() + tasks.size());
    }

    private SchemaRuleReferenceVO toReference(Map<String, Object> reference) {
        return new SchemaRuleReferenceVO(String.valueOf(reference.get("id")),
                (String) reference.get("name"), (String) reference.get("code"),
                (String) reference.get("tenantId"), (String) reference.get("group"),
                (String) reference.get("appName"), toEnabled(reference.get("status")));
    }

    private Boolean toEnabled(Object value) {
        if (value == null) {
            return Boolean.TRUE;
        }
        if (value instanceof Boolean flag) {
            return flag;
        }
        if (value instanceof Number number) {
            return number.intValue() != 0;
        }
        return !"0".equals(String.valueOf(value));
    }

    private SchemaRuleTemplate requireByCode(String templateCode) {
        ArgumentAssert.notEmpty(templateCode, "模板编码不能为空");
        SchemaRuleTemplate template = schemaRuleTemplateRepository.getOne(
                new LambdaQueryWrapper<SchemaRuleTemplate>()
                        .eq(SchemaRuleTemplate::getTemplateCode, templateCode).last("LIMIT 1"));
        ArgumentAssert.notNull(template, "结构规则模板不存在：" + templateCode);
        return template;
    }

    private SchemaRuleTemplate requireSwitchTarget(SchemaRuleTemplate source, String targetCode) {
        ArgumentAssert.notEmpty(targetCode, "目标模板编码不能为空");
        ArgumentAssert.isTrue(!Objects.equals(source.getTemplateCode(), targetCode), "目标模板不能是源模板本身");
        SchemaRuleTemplate target = requireByCode(targetCode);
        ArgumentAssert.isTrue(Objects.equals(source.getSchemaKind(), target.getSchemaKind()),
                "两个模板不属于同一结构规则种类，不能切换引用");
        ArgumentAssert.isTrue(Boolean.TRUE.equals(target.getStatus()), "目标模板已停用，不能切换引用");
        return target;
    }

    private String summaryOf(SchemaRuleTemplate template) {
        return schemaRuleRenderer.render(kindOf(template.getSchemaKind()), typeOf(template.getSkeletonType()),
                template.getSkeletonConfig()).summary();
    }

    private void fillReferenceCount(List<SchemaRuleTemplateVO> views) {
        if (views.isEmpty()) {
            return;
        }
        Map<Long, Long> counts = new LinkedHashMap<>();
        for (Map<String, Object> row : schemaRuleTemplateRepository.listReferenceCounts()) {
            counts.put(Long.parseLong(String.valueOf(row.get("templateId"))),
                    Long.parseLong(String.valueOf(row.get("cnt"))));
        }
        views.forEach(view -> view.setReferenceCount(counts.getOrDefault(view.getId(), 0L)));
    }

    private LambdaQueryWrapper<SchemaRuleTemplate> buildQuery(SchemaRuleTemplateDTO query) {
        LambdaQueryWrapper<SchemaRuleTemplate> wrapper = new LambdaQueryWrapper<>();
        if (query == null) {
            return wrapper.orderByAsc(SchemaRuleTemplate::getSort, SchemaRuleTemplate::getId);
        }
        wrapper.eq(query.getSchemaKind() != null && !query.getSchemaKind().isBlank(),
                        SchemaRuleTemplate::getSchemaKind, query.getSchemaKind())
                .eq(query.getSkeletonType() != null && !query.getSkeletonType().isBlank(),
                        SchemaRuleTemplate::getSkeletonType, query.getSkeletonType())
                .eq(query.getStatus() != null, SchemaRuleTemplate::getStatus, query.getStatus())
                .and(hasText(query.getApplicableRoles()), nested -> nested
                        .isNull(SchemaRuleTemplate::getApplicableRoles)
                        .or().apply("FIND_IN_SET({0}, applicable_roles) > 0", query.getApplicableRoles()))
                .and(hasText(query.getApplicableRpcTypes()), nested -> nested
                        .isNull(SchemaRuleTemplate::getApplicableRpcTypes)
                        .or().apply("FIND_IN_SET({0}, applicable_rpc_types) > 0", query.getApplicableRpcTypes()))
                .eq(query.getVendorName() != null && !query.getVendorName().isBlank(),
                        SchemaRuleTemplate::getVendorName, query.getVendorName())
                .and(query.getKeyword() != null && !query.getKeyword().isBlank(),
                        nested -> nested.like(SchemaRuleTemplate::getTemplateCode, query.getKeyword().trim())
                                .or().like(SchemaRuleTemplate::getTemplateName, query.getKeyword().trim()))
                .orderByAsc(SchemaRuleTemplate::getSort, SchemaRuleTemplate::getId);
        return wrapper;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private void assertCodeFormat(String templateCode) {
        ArgumentAssert.notEmpty(templateCode, "模板编码不能为空");
        ArgumentAssert.isTrue(TEMPLATE_CODE_PATTERN.matcher(templateCode).matches(),
                "模板编码须为三段大写字母、数字或下划线，以点分隔");
    }

    private void assertCodeAvailable(String templateCode, Long excludeId) {
        if (templateCode == null || templateCode.isBlank()) {
            return;
        }
        LambdaQueryWrapper<SchemaRuleTemplate> wrapper = new LambdaQueryWrapper<SchemaRuleTemplate>()
                .eq(SchemaRuleTemplate::getTemplateCode, templateCode);
        if (excludeId != null) {
            wrapper.ne(SchemaRuleTemplate::getId, excludeId);
        }
        ArgumentAssert.isTrue(schemaRuleTemplateRepository.count(wrapper) == 0, "模板编码已存在");
    }

    private void assertNameAvailable(String templateName, Long excludeId) {
        if (templateName == null || templateName.isBlank()) {
            return;
        }
        LambdaQueryWrapper<SchemaRuleTemplate> wrapper = new LambdaQueryWrapper<SchemaRuleTemplate>()
                .eq(SchemaRuleTemplate::getTemplateName, templateName);
        if (excludeId != null) {
            wrapper.ne(SchemaRuleTemplate::getId, excludeId);
        }
        ArgumentAssert.isTrue(schemaRuleTemplateRepository.count(wrapper) == 0, "模板名称已存在");
    }

    private String buildDependencyMessage(SchemaRuleTemplate template, long references) {
        return "已有 " + references + " 个资源或任务在使用「" + template.getTemplateName()
                + "」，不能修改定义或停用；要调整请复制为新模板后切换引用";
    }

    private SchemaRuleKindEnum kindOf(String schemaKind) {
        ArgumentAssert.notEmpty(schemaKind, "结构规则种类不能为空");
        try {
            return SchemaRuleKindEnum.valueOf(schemaKind);
        } catch (IllegalArgumentException ex) {
            throw new ArgumentException("结构规则种类非法：" + schemaKind);
        }
    }

    private SchemaRuleSkeletonTypeEnum typeOf(String skeletonType) {
        ArgumentAssert.notEmpty(skeletonType, "模板类型不能为空");
        try {
            return SchemaRuleSkeletonTypeEnum.valueOf(skeletonType);
        } catch (IllegalArgumentException ex) {
            throw new ArgumentException("模板类型非法：" + skeletonType);
        }
    }
}
