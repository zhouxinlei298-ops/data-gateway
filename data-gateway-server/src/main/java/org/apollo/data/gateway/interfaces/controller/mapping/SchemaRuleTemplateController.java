package org.apollo.data.gateway.interfaces.controller.mapping;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.github.sparkzxl.web.annotation.ResponseResult;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import org.apollo.data.gateway.domain.model.vo.mapping.SchemaRuleTemplateVO;
import org.apollo.data.gateway.domain.model.dto.mapping.SchemaRuleTemplateDTO;

import org.apollo.data.gateway.application.service.mapping.SchemaRuleTemplateService;

/**
 * <p>
 * 结构规则模板 接口管理
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-12-30 15:15:27
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/schema-rule-template")
@Tag(name = "结构规则模板管理")
@RequiredArgsConstructor
public class SchemaRuleTemplateController {

    private final SchemaRuleTemplateService schemaRuleTemplateService;

    @Operation(summary = "结构规则模板分页查询", method="POST")
    @Parameters({
        @Parameter(name = "current", description = "当前页", example = "1"),
        @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "结构规则模板分页查询")
    @PostMapping("/page")
    public Page<SchemaRuleTemplateVO> schemaRuleTemplatePage(@RequestParam(value="current") Integer current,@RequestParam(value="size") Integer size,
                                                    @RequestBody SchemaRuleTemplateDTO schemaRuleTemplateDto) {
        return schemaRuleTemplateService.page(new Page<>(current, size), schemaRuleTemplateDto);
    }

    @Operation(summary = "结构规则模板列表查询", method="POST")
    @HttpRequestLog(value = "结构规则模板列表查询")
    @PostMapping("/list")
    public List<SchemaRuleTemplateVO> schemaRuleTemplateList(@RequestBody SchemaRuleTemplateDTO schemaRuleTemplateDto) {
        return schemaRuleTemplateService.list(schemaRuleTemplateDto);
    }

    @Operation(summary = "结构规则模板详情查询", method="GET")
    @HttpRequestLog(value = "结构规则模板详情查询")
    @GetMapping("/getById")
    public SchemaRuleTemplateVO getSchemaRuleTemplateById(@RequestParam(value="id") Long id) {
        return schemaRuleTemplateService.getById(id);
    }
}
