package org.apollo.data.gateway.interfaces.controller.mapping;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import com.github.sparkzxl.web.annotation.ResponseResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.mapping.SchemaRuleTemplateService;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleSwitchDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleTemplateDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleTemplatePreviewDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleTemplateSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleTemplateStatusDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleTemplateUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.SchemaRulePreviewVO;
import org.apollo.data.gateway.domain.model.vo.mapping.SchemaRuleReferencesVO;
import org.apollo.data.gateway.domain.model.vo.mapping.SchemaRuleSwitchPreviewVO;
import org.apollo.data.gateway.domain.model.vo.mapping.SchemaRuleTemplateVO;
import org.apollo.data.gateway.infrastructure.entity.mapping.SchemaRuleTemplate;
import org.apollo.data.gateway.infrastructure.framework.resolver.skeleton.SchemaRuleSkeletonVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 结构规则模板管理接口。模板为全局配置，不提供删除与导入导出。
 *
 * @author zhouxinlei
 * @since 2026-12-30
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/schema-rule-template")
@Tag(name = "结构规则模板管理")
@RequiredArgsConstructor
public class SchemaRuleTemplateController {

    private final SchemaRuleTemplateService schemaRuleTemplateService;

    @Operation(summary = "结构规则模板分页查询", method = "POST")
    @HttpRequestLog(value = "结构规则模板分页查询")
    @PostMapping("/page")
    public Page<SchemaRuleTemplateVO> page(@RequestParam(value = "current") Integer current,
            @RequestParam(value = "size") Integer size, @RequestBody SchemaRuleTemplateDTO query) {
        return schemaRuleTemplateService.page(new Page<>(current, size), query);
    }

    @Operation(summary = "结构规则模板列表查询", method = "POST")
    @HttpRequestLog(value = "结构规则模板列表查询")
    @PostMapping("/list")
    public List<SchemaRuleTemplateVO> list(@RequestBody SchemaRuleTemplateDTO query) {
        return schemaRuleTemplateService.list(query);
    }

    @Operation(summary = "结构规则模板详情查询", method = "GET")
    @HttpRequestLog(value = "结构规则模板详情查询")
    @GetMapping("/getById")
    public SchemaRuleTemplateVO getById(@RequestParam(value = "id") Long id) {
        return schemaRuleTemplateService.getById(id);
    }

    @Operation(summary = "按编码查询结构规则模板", method = "GET")
    @HttpRequestLog(value = "按编码查询结构规则模板")
    @GetMapping("/getByTemplateCode")
    public SchemaRuleTemplateVO getByTemplateCode(@RequestParam(value = "templateCode") String templateCode) {
        return schemaRuleTemplateService.getByTemplateCode(templateCode);
    }

    @Operation(summary = "骨架声明查询", method = "GET")
    @HttpRequestLog(value = "结构规则骨架声明查询")
    @GetMapping("/skeleton/list")
    public List<SchemaRuleSkeletonVO> listSkeletons() {
        return schemaRuleTemplateService.listSkeletons();
    }

    @Operation(summary = "模板预览与占用检查", method = "POST")
    @HttpRequestLog(value = "结构规则模板预览")
    @PostMapping("/preview")
    public SchemaRulePreviewVO preview(@RequestBody SchemaRuleTemplatePreviewDTO dto) {
        return schemaRuleTemplateService.preview(dto);
    }

    @Operation(summary = "结构规则模板新增", method = "POST")
    @HttpRequestLog(value = "结构规则模板新增")
    @PostMapping("/save")
    public boolean save(@Validated @RequestBody SchemaRuleTemplateSaveDTO dto) {
        return schemaRuleTemplateService.save(dto);
    }

    @Operation(summary = "结构规则模板修改", method = "POST")
    @HttpRequestLog(value = "结构规则模板修改")
    @PostMapping("/update")
    public boolean update(@Validated @RequestBody SchemaRuleTemplateUpdateDTO dto) {
        return schemaRuleTemplateService.updateById(dto);
    }

    @Operation(summary = "结构规则模板启停", method = "POST")
    @HttpRequestLog(value = "结构规则模板启停")
    @PostMapping("/updateStatus")
    public boolean updateStatus(@RequestBody SchemaRuleTemplateStatusDTO dto) {
        return schemaRuleTemplateService.updateStatus(dto.getId(), dto.getStatus());
    }

    @Operation(summary = "模板引用清单", method = "GET")
    @HttpRequestLog(value = "结构规则模板引用清单")
    @GetMapping("/references")
    public SchemaRuleReferencesVO references(@RequestParam(value = "templateCode") String templateCode) {
        return schemaRuleTemplateService.references(templateCode);
    }

    @Operation(summary = "切换引用预览", method = "POST")
    @HttpRequestLog(value = "结构规则模板切换引用预览")
    @PostMapping("/switchReferences/preview")
    public SchemaRuleSwitchPreviewVO switchPreview(@RequestBody SchemaRuleSwitchDTO dto) {
        return schemaRuleTemplateService.switchPreview(dto);
    }

    @Operation(summary = "切换引用", method = "POST")
    @HttpRequestLog(value = "结构规则模板切换引用")
    @PostMapping("/switchReferences")
    public boolean switchReferences(@RequestBody SchemaRuleSwitchDTO dto) {
        return schemaRuleTemplateService.switchReferences(dto);
    }
}
